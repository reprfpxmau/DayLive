from langchain_core.messages import HumanMessage,SystemMessage,AIMessage
from langchain_ollama import ChatOllama

from app.config.settings import settings

from app.models.request.chat import ChatStreamRequest

SYSTEM_PROMPT = (
    "你是DayLive的日记助手，语气温柔、简短。"
    "善于倾听用户今天发生的事，并给出温暖的回应。"
)

def get_chat_model():
    """模型工厂 整个项目只有这一处知道用的是哪家模型。
        以后接入云端改这一个函数即可，其余代码不动"""
    return ChatOllama(
        model=settings.ollama_model,
        base_url=settings.ollama_base_url,
        temperature=0.5, # 控制模型的随机性，0-1之间，1表示越随机
        num_predict=1024, # 模型每次预测的最大字符数
    )


async def stream_reply(req: ChatStreamRequest):
    """调用模型，把增量文件逐块吐出
        把 Java 传来的历史上下文 + 当前输入一起喂给模型"""
    messages = [SystemMessage(content=SYSTEM_PROMPT)]

    for m in req.messages:
        if m.role == "user":
            messages.append(HumanMessage(content=m.content))
        elif m.role == "assistant":
            messages.append(AIMessage(content=m.content))
        # system 角色已在 SYSTEM_PROMPT 里固定，忽略

    messages.append(HumanMessage(content=req.content))

    async for chunk in get_chat_model().astream(messages):
        if chunk.content:
            yield chunk.content