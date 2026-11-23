import logging
import re

from app.models.request.event import EventItem

logger = logging.getLogger(__name__)

EVENT_TYPES = {"work", "life", "study", "health", "social",
               "entertainment", "travel", "other"}
EVENT_EMOTIONS = {"happy", "sad", "calm", "angry", "surprised",
                  "anxious", "moved", "neutral"}

def normalize_events(raw_events, known_turns: set, fallback_turn: str | None = None):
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
        if not turns and fallback_turn:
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