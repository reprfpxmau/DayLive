import json
import logging
import re

from langchain_core.messages import HumanMessage, SystemMessage
from app.core.chains.chat_chain import get_chat_model
from app.models.request.event import EventExtractRequest,EventExtractResult,EventItem

logger = logging.getLogger(__name__)

EVENT_TYPES = {"work", "life", "study", "health", "social",
               "entertainment", "travel", "other"}
EVENT_EMOTIONS = {"happy", "sad", "calm", "angry", "surprised",
                  "anxious", "moved", "neutral"}

EVENT_SYSTEM_PROMPT = (
    "你是一个事件抽取助手。你会把用户某一天的对话抽取事件。"
    "只输出JSON，不要输出任何解释、不要加代码块标记。"
)
EVENT_USER_TEMPLATE = """
    日期：{date}
    待抽取的对话（每行前缀是该轮的 turn_id）：
    {transcript}
    当日已有事件（避免重复抽取）：
    {existing_events}
    请严格按以下 JSON 格式输出：
    {{
        "events": [
            {{
                "event_type": "work / life / study / health / social / entertainment / travel / other 之一",
                "event_name": "事件名称，不超过50个字",
                "event_time": "HH:mm，用户没提就填 null",
                "location": "地点或null",
                "emotion": "happy / sad / calm / angry / surprised / anxious / moved / neutral 或 null",
                "summary": "事件摘要，不超过200个字",
                "people_involved": ["涉及人物（人名/称呼），没有就空数组"],
                "source_turn_ids": ["只能从上面出现过的 turn_id 里选"],
                "confidence": 0.0
            }}
        ]
    }}
    注意：
    1. 只抽取用户真实提到的事，不要编造
    2. 与「已有事件」是同一件事的，不要重复输出
    3. 没有事件输出 []
    4. 最多 10 条；event_time 只能是 HH:mm 或 null
    5. 不要输出 JSON 以外的任何内容
    6. confidence 必须根据内容真实评估（0~1 之间的小数），不要照抄示例数字
"""

def build_transcript(req:EventExtractRequest) -> str:
    """把user消息拼成纯文本（带 turn_id）"""
    lines = [f"[{m.turn_id}] 我：{m.content}" 
             for m in req.messages 
                if m.role == "user"]
    return "\n".join(lines)
def render_existing(req:EventExtractRequest) -> str:
    """把已存在的事件用段列表表示"""
    if not req.existing_events:
        return "无"
    return "\n".join(
        f" - {e.event_type} / {e.event_name} / {e.event_time or '-'}" 
        for e in req.existing_events)
async def extract_events(req:EventExtractRequest) -> EventExtractResult:
    # 1.拼接transcript
    transcript = build_transcript(req)
    if not transcript:
        return EventExtractResult(events=[])
    # 2.拼接prompt
    prompt = EVENT_USER_TEMPLATE.format(
        date=req.belong_date,
        transcript=transcript,
        existing_events=render_existing(req)
    )
    # 3.调用模型
    result = await get_chat_model().ainvoke([
        SystemMessage(content=EVENT_SYSTEM_PROMPT),
        HumanMessage(content=prompt)
    ])
    # 4.解析JSON
    data = parse_json(result.content)
    known_turns = {m.turn_id for m in req.messages}
    fallback_turn = next(m.turn_id for m in req.messages if m.role == "user")
    return EventExtractResult(
        events=normalize_events(data.get("events"), known_turns, fallback_turn)
    )

def parse_json(raw:str) -> dict:
    """解析模型输出；失败返回空 dict，不抛异常"""
    text = (raw or "").strip()
    if text.startswith("```"):
        text = re.sub(r"^```[a-zA-Z]*\n?", "", text)
        text = re.sub(r"\n?```$", "", text).strip()
    start,end = text.find("{"),text.rfind("}")
    if start == -1 or end <= start:
        return {}
    try:
        return json.loads(text[start:end+1])
    except Exception:
        logger.warning(f"解析JSON失败：{text}")
        return {}
def normalize_events(raw_events, known_turns: set, fallback_turn: str):
    """7 条清洗规则集中在这里"""
    if not isinstance(raw_events, list):
        return []
    events = []
    for item in raw_events:
        if not isinstance(item, dict):
            continue
        # 规则 1
        name = _text(item.get("event_name"), 50)
        if not name:
            continue
        # 规则 6：置信度
        confidence = _confidence(item.get("confidence"))
        if confidence is not None and confidence < 0.6:
            continue
        # 规则 2
        event_type = str(item.get("event_type") or "").strip()
        if event_type not in EVENT_TYPES:
            event_type = "other"
        # 规则 3
        emotion = str(item.get("emotion") or "").strip() or None
        if emotion is not None and emotion not in EVENT_EMOTIONS:
            emotion = None
        # 规则 5
        turns = [str(t) for t in (item.get("source_turn_ids") or []) if str(t) in known_turns]
        if not turns:
            turns = [fallback_turn]
        raw_people = item.get("people_involved")
        if not isinstance(raw_people, list):
            raw_people = []
        people = [_text(p, 50) for p in raw_people]
        people = list(dict.fromkeys(p for p in people if p))[:10]
        events.append(EventItem(
            event_type=event_type,
            event_name=name,
            event_time=_time(item.get("event_time")),   # 规则 4
            location=_text(item.get("location"), 200),
            emotion=emotion,
            summary=_text(item.get("summary"), 200),
            people_involved=people,
            source_turn_ids=turns,
            confidence=confidence,
        ))
        # 规则 7
        if len(events) >= 10:
            break
    return events

def _confidence(value):
    """转 float；大于 1 截断为 1；非法返回 None"""
    if value is None:
        return None
    try:
        conf = float(value)
    except (TypeError, ValueError):
        return None
    return min(conf, 1.0)

def _time(value):
    """只接受 HH:mm"""
    text = str(value).strip() if value is not None else ""
    return text if re.fullmatch(r"\d{2}:\d{2}", text) else None
def _text(value, limit: int):
    if value is None:
        return None
    text = str(value).strip()
    if not text or text.lower() == "null":
        return None
    return text[:limit]