from typing import List,Literal
from pydantic import BaseModel,Field

class ChatMessage(BaseModel):
    """一条上下文消息(对应Java的ChatStreamRequest.ChatMessage内部类)"""
    role:Literal["system","user","assistant"] = Field(description="角色")
    content:str = Field(min_length =1,description="消息内容")

class ChatStreamRequest(BaseModel):
    """聊天流请求(对应Java的ChatStreamRequest类)"""
    turn_id:str = Field(min_length=1,description="会话轮次ID")
    user_id:int = Field(gt= 0,description="用户ID")
    content:str = Field(min_length=1,max_length=2000,description="用户输入内容")
    messages:List[ChatMessage] = Field(default_factory=list,description="上下文消息")

