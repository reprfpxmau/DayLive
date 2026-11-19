import json
import logging
import re

from langchain_core.messages import HumanMessage, SystemMessage

from app.core.chains.chat_chain import get_chat_model
from app.models.request.diary import DiaryGenerateRequest, DiaryGenerateResult

# 日志配置
logger = logging.getLogger(__name__)

DIARY_SYSTEM_PROMPT = (
    "你是一个温柔的生活记录助手。你会把用户某一天的对话整理成一篇第一人称日记。"
    "只输出JSON，不要输出任何解释、不要加代码块标记。"
)

DIARY_USER_TEMPLATE = """

    日期：{date}
    当天的对话记录：
    {transcript}

    请根据上面的对话，写一篇第一人称笔记，严格按照以下JSON格式输出：
    {{
        "title": "日记标题，不超过20个字",
        "content": "日记正文，200到400字，第一人称，语气自然温暖",
        "mood": "心情，只能从这些里选一个：开心、平静、难过、焦虑、疲惫、兴奋",
        "weather": "天气，如果对话里没提到就填 未知"
    }}
    注意：
    1. 只写对话里真实发生过的事，不要编造
    2. 不要输出 JSON 以外的任何内容
"""

MOOD_LIST = ["开心", "平静", "难过", "焦虑", "疲惫", "兴奋"]


# 步骤1 构建transcript
def build_transcript(req: DiaryGenerateRequest) -> str:
    """把对话消息拼成纯文本（带 turn_id，后续做事件抽取时可以直接用）"""
    lines = []
    for m in req.messages:
        who = "我" if m.role == "user" else "助手"
        lines.append(f"[{m.turn_id}] {who}：{m.content}")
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
    return DiaryGenerateResult(**data)
