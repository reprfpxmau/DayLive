"""
请求体模型（对应大纲 1.3 Java ↔ Python 通信契约）
- 与 Java 侧的 DTO 保持字段一致
- 最终应从 docs/shared/schemas/ JSON Schema 自动生成
"""
from pydantic import BaseModel, Field
from typing import Optional, Literal


# === 对话请求 ===

class ChatMessage(BaseModel):
    turn_id: str
    role: Literal["user", "assistant", "system"]
    content: str


class ChatStreamRequest(BaseModel):
    """流式对话请求 → POST /internal/ai/chat/stream"""
    turn_id: str = Field(..., description="轮次 ID，用于取消追踪 + 幂等")
    session_id: Optional[str] = None
    user_id: str
    messages: list[ChatMessage] = Field(..., description="完整对话历史，最后一条是用户提问")
    long_term_memories: Optional[list[str]] = Field(default=None, description="长期记忆文本列表（Java 已召回）")
    daily_summaries: Optional[list[str]] = Field(default=None, description="最近 3 天摘要")
    current_date: Optional[str] = None
    current_time: Optional[str] = None
    timezone: Optional[str] = "Asia/Shanghai"


class ChatCompleteRequest(BaseModel):
    """非流式 AI 回复 → POST /internal/ai/chat/complete（事件提取/摘要等内部调用）"""
    task_type: Literal["event_extract", "memory_extract", "summary", "other"]
    user_id: str
    belong_date: Optional[str] = None
    messages: list[ChatMessage]


# === 日记请求 ===

class DiaryMessage(BaseModel):
    turn_id: str
    role: str
    content: str
    exclude_from_diary: bool = Field(default=False, description="Java 侧标记要排除的 turn")


class DiaryGenerateRequest(BaseModel):
    diary_id: str
    user_id: str
    belong_date: str
    messages: list[DiaryMessage]
    valid_memory_ids: Optional[list[str]] = None  # Java 传白名单，Python 侧再做 Redis 二次校验


# === 记忆请求 ===

class MemoryRecallRequest(BaseModel):
    user_id: str
    query: str
    top_k: int = 10


class MemoryEmbeddingItem(BaseModel):
    memory_id: str
    content: str


class MemoryEmbeddingRequest(BaseModel):
    items: list[MemoryEmbeddingItem]


# === 取消请求 ===

class CancelRequest(BaseModel):
    turn_id: str
