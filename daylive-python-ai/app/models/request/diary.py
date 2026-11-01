from typing import List
from pydantic import BaseModel,Field

class DiaryMessage(BaseModel):
    """对话消息(只保留生成日记需要的字段)"""
    role:str = Field(description="user / assistant")
    content:str = Field(min_length=1)

class DiaryGenerateRequest(BaseModel):
    """生成日记请求"""
    user_id:int = Field(gt=0)
    diary_date:str = Field(min_length=10,max_length=10,description="YYYY-MM-DD")
    messages:List[DiaryMessage] = Field(default_factory=list)

class DiaryGenerateResult(BaseModel):
    """生成日记结果"""
    title:str
    content:str
    mood:str
    weather:str
    word_count:int