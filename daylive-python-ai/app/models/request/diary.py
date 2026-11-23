from typing import List
from pydantic import BaseModel, Field
from app.models.request.event import EventItem

class DiaryMessage(BaseModel):
    """对话消息（带轮次 ID，后续事件抽取需要）"""
    turn_id: str = Field(min_length=1, description="轮次 ID")
    role: str = Field(description="user / assistant")
    content: str = Field(min_length=1)


class DiaryGenerateRequest(BaseModel):
    """生成日记请求（内部接口统一 snake_case）"""
    diary_id: int = Field(gt=0, description="Java 预建的日记 ID")
    belong_date: str = Field(min_length=10, max_length=10, description="归属日期 YYYY-MM-DD")
    messages: List[DiaryMessage] = Field(default_factory=list)
    valid_memory_ids: List[int] = Field(default_factory=list)
    exclude_turn_ids: List[str] = Field(default_factory=list)


class DiaryGenerateResult(BaseModel):
    """生成日记结果（word_count 由 Java 重算，Python 不返回）"""
    title: str
    content: str
    mood: str
    weather: str
    events: List[EventItem] = Field(default_factory=list)

class DiaryMessage(BaseModel):
    turn_id: str = Field(min_length=1)
    role: str = Field(description="user / assistant")
    content: str = Field(min_length=1)
    created_at: Optional[str] = Field(default=None, description="消息发送时间 yyyy-MM-dd HH:mm")
