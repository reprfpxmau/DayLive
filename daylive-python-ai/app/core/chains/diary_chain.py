import json
import logging
import re

from langchain_core.messages import HumanMessage, SystemMessage

from app.core.chains.chat_chain import get_chat_model
from app.models.request.diary import DiaryGenerateRequest, DiaryGenerateResult, EventItem
from app.core.chains.event_utils import normalize_events

# 日志配置
logger = logging.getLogger(__name__)

DIARY_SYSTEM_PROMPT = (
    "你是一个真实生活日记的代笔人，风格像大学生在手机上随手记录。"
    "只依据用户本人说过的话，不编造、不概括、不美化。"
    "句子短、口语化，不写作文腔和鸡汤。"
    "只输出JSON，不要输出任何解释、不要加代码块标记。"
)

DIARY_USER_TEMPLATE = """

    日期：{date}
    用户当天说过的话（每行开头方括号里是该条消息的发送时间）：
    {transcript}

    时间规则（优先级从高到低）：
    1. 用户明确说了绝对时间（如“11月20日下午三点”）：直接用这个日期和时间
    2. 用户说了相对时间（“昨天”“前天”“上周五”“三天前”）：
    - 以该条消息的发送时间为基准往前推算，正文写推算后的真实日期
    - 例：消息发送时间 11月22日 15:19，用户说“昨天下午三点”
        → 写成“11月21日下午3点”
    3. 用户只说了模糊时段（“今天”“上午”“下午”“晚上”）：
    - 日期用该条消息的发送日期
    - 具体时分用发送时间的时分，可以加“左右”
    4. 用户完全没提时间：直接用该条消息的发送时间（日期 + 时分）
    5. 同一天的事件，日期只在正文第一次出现时写全，后面只写时分
    - 例：“11月22日下午三点半开会，四点多讨论需求，晚上七点和xsx吃饭”
    - 如果日期发生变化（比如中间提到“昨天”），重新写全日期
    6. events.event_time 填 HH:mm
    7. events.summary 写时间时遵守第 5 条：同一天第一次写全日期，之后只写时分
    8. 推算完日期后自己检查一遍，确保“昨天”确实是发送日期的前一天

    写作要求：
    1. 只写用户本人说过的事；助手的话不是事实，不能作为依据
    2. 必须原样保留用户提到的专有信息：
       - 人名：用户说“xsx”就写“xsx”，不能改成“同学/朋友”，人名可能会是拼音或英文缩写或者简写
       - 例：“xsx”、“bxl”、“杰”
       - 地点：用户说“课室”就写“课室”，不能省略
       - 时间、物品、数字同理
    3. 按时间顺序写清楚每件事：什么时候、和谁、在哪里、做了什么、结果怎样、当时心情
       （具体时间怎么写，严格按上面的“时间规则”）
    4. 正文不少于 250 字，不超过 450 字；不足 250 字就继续补对话里的细节
    5. 口语化：多用短句，可以用“然后、结果、挺、有点、反正”这类词
    6. 禁止书面腔和套话，不要出现：
       “随着”“伴随着”“不禁”“油然而生”“仿佛”“收获颇丰”
       “虽然累但很充实”“整个过程……”“不得不说”
    7. 不要写总结段和鸡汤结尾；最后一句停在具体的事或感受上
    8. 不要添加对话里没有的人物、地点、天气、事件
    9. events 里每条事件只要有人物或地点，正文就必须写到

    请严格按照以下JSON格式输出：
    {{
        "title": "日记标题，不超过20个字",
        "content": "日记正文，250到450字，第一人称，口语化",
        "mood": "心情，只能从这些里选一个：开心、平静、难过、焦虑、疲惫、兴奋",
        "weather": "天气，如果对话里没提到就填 未知",
        "events": [
            {{
                "event_type": "work / life / study / health / social / entertainment / travel / other 之一",
                "event_name": "事件名称，不超过50字",
                "event_time": "HH:mm，用户没提就用该条消息发送时间的时分",
                "location": "地点或 null",
                "emotion": "happy / sad / calm / angry / surprised / anxious / moved / neutral 或 null",
                "summary": "包含时间（同一天首次写全日期，之后只写时分），不超过200字",
                "people_involved": ["涉及人物，没有就空数组"],
                "source_turn_ids": ["只能从上面出现过的 turn_id 里选"],
                "confidence": 0.9
            }}
        ]
    }}

    反例（禁止这样写）：
    “今天是周日，但我依然要上课。完成了事件抽取的功能，和同学一起测试，感觉非常开心。虽然累了一天，但收获颇丰。”
    问题：把具体人名写成“同学”，漏掉“课室”，没有具体时间，只有概括，结尾是套话。

    注意：
    1. 只写对话里真实发生过的事，不要编造
    2. 同一主题的连续多轮对话合并为一个事件，不同主题才拆开
    3. 没有事件时 events 输出 []
    4. 事件最多 10 条
    5. 只输出 JSON
"""

MOOD_LIST = ["开心", "平静", "难过", "焦虑", "疲惫", "兴奋"]


# 步骤1 构建transcript
def build_transcript(req: DiaryGenerateRequest) -> str:
    """把对话消息拼成纯文本（带 turn_id，后续做事件抽取时可以直接用）
        只保留用户发言，并在每行前带上该条消息的发送时间，格式为 HH:mm
    """
    lines = []
    for m in req.messages:
        if m.role != "user":
            continue
        time_prefix = f"[{m.created_at}]" if m.created_at else ""
        lines.append(f"{time_prefix}[{m.turn_id}] 我：{m.content}")
    return "\n".join(lines)

# 步骤4 解析JSON
def parse_diary_json(raw: str, transcript: str) -> dict:
    """解析模型输出的JSON，失败时降级，保证不抛异常"""
    text = raw.strip()

    # 去掉可能存在的```json包裹
    if text.startswith("```"):
        text = re.sub(r"^```[a-zA-Z]*\n?", "", text)
        text = re.sub(r"\n?```$", "", text).strip()

    start = text.find("{")
    end = text.rfind("}")
    if start != -1 and end != -1 and end > start:
        candidate = text[start:end + 1]
        try:
            data = json.loads(candidate)
            if data.get("content"):
                return {
                    "title": str(data.get("title") or "")[:50],
                    "content": str(data["content"]),
                    "mood": data.get("mood") if data.get("mood") in MOOD_LIST else "平静",
                    "weather": str(data.get("weather") or "未知"),
                    "events": data.get("events", [] or []),
                }
        except Exception:
            logger.warning("日记JSON解析失败")
    logger.warning("降级处理")
    fallback_content = text if text else transcript
    first_line = fallback_content.split("\n")[0]
    return {
        "title": first_line[:20] if first_line else "这一天的记录",
        "content": fallback_content,
        "mood": "平静",
        "weather": "未知",
        "events": [],
    }


async def generate_diary(req: DiaryGenerateRequest) -> DiaryGenerateResult:
    """调用模型生成日记"""
    # 1. 将用户对话转为文本transcript
    transcript = build_transcript(req)
    if not transcript.strip():
        raise ValueError("当天没有对话记录")
    # 2. 构建用户消息提示词prompt
    prompt = DIARY_USER_TEMPLATE.format(date=req.belong_date, transcript=transcript)
    # 3. 调用模型
    model = get_chat_model()
    result = await model.ainvoke([
        SystemMessage(content=DIARY_SYSTEM_PROMPT),
        HumanMessage(content=prompt),
    ])
    # 4. 解析JSON，并通过 Pydantic 再校验一次
    data = parse_diary_json(result.content, transcript)
    known_turns = {m.turn_id for m in req.messages}
    data["events"] = normalize_events(data.get("events"), known_turns, None)
    return DiaryGenerateResult(**data)
