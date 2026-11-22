from datetime import date
from typing import List, Literal, Optional

from pydantic import BaseModel, Field, field_validator

# 事件抽取模块

# 单条对话上下文消息，传给大模型用来抽取事件
class EventMessage(BaseModel):
    """ 一条待抽取事件的对话消息 """
    turn_id:str = Field(min_length=1, description="轮次 ID")
    role: Literal["user", "assistant", "system"] = Field(description="消息角色")
    content: str = Field(min_length=1, description="消息内容")

# 单条已存在事件，用于对比相同事件是否已生成，避免重复抽取
class ExistingEvent(BaseModel):
    """ 已存在的事件 """
    event_type:str
    event_name:str
    event_time:Optional[str] = None

# 事件抽取请求参数
class EventExtractRequest(BaseModel):
    """ 事件抽取请求 """
    task_type: Literal["event_extract"] = Field(description="固定 event_extract")
    user_id: int = Field(gt=0)
    belong_date: str = Field(min_length=10, max_length=10, description="YYYY-MM-DD")
    messages: List[EventMessage] = Field(min_length=1)
    existing_events: List[ExistingEvent] = Field(default_factory=list)

    @field_validator("belong_date")
    @classmethod
    def check_date(cls, v: str) -> str:
        try:
            date.fromisoformat(v)
        except ValueError as e:
            raise ValueError("belong_date 必须是合法的 YYYY-MM-DD") from e
        return v

# 返回参数的事件项
class EventItem(BaseModel):
    """ 事件项 """
    event_type:str
    event_name:str
    event_time:Optional[str] = None
    location:Optional[str] = None
    emotion:Optional[str] = None
    summary:Optional[str] = None
    people_involved:List[str] = Field(default_factory=list)
    source_turn_ids:List[str] = Field(default_factory=list)
    confidence:Optional[float] = None

# 返回参数的事件抽取结果
class EventExtractResult(BaseModel):
    """ 返回事件抽取结果 """
    events: List[EventItem] = Field(default_factory=list)