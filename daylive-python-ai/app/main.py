"""
DayLive Python AI 服务 —— FastAPI 入口
=========================================
职责：作为 Spring Boot 和大模型之间的 AI 网关，
     负责 Prompt 组装、LangChain 调用、流式 SSE 转发、
     记忆召回 / embedding、异步任务处理等。

当前版本（v0.1.0）：Mock 骨架，SSE 逐字输出固定回复，先打通 Java↔Python↔前端 链路。
后续迭代：替换为 LangChain 真实调用 + DashVector 向量检索。

启动方式：
    cd D:\\DayLive\\daylive-python-ai
    .\\.venv\\Scripts\\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8081 --reload
"""
import asyncio
import json
from typing import Optional

from fastapi import FastAPI, Depends
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field

from app.config.settings import settings
from app.api.deps import verify_internal_key


# ============ FastAPI 实例 ============

app = FastAPI(
    title=settings.app_name,
    version=settings.app_version,
    description="DayLive AI 网关（Python → LangChain → 境内大模型）",
)

# 开发环境放开跨域（Spring Boot 在同一台机器的不同端口调用会触发 CORS）
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

# 用于存储正在进行的流式任务，支持取消
# key: turn_id, value: asyncio.Task
_active_stream_tasks: dict[str, asyncio.Task] = {}


# ============ 请求/响应模型 ============

class ChatStreamRequest(BaseModel):
    """流式对话请求（Java → Python）"""
    turn_id: str = Field(..., description="对话轮次 ID，Java 侧生成")
    user_id: int
    content: str = Field(..., description="本轮用户输入的纯文本")
    messages: list[dict] = Field(default_factory=list, description="历史消息 [{role, content}]")
    recalled_memories: Optional[list[dict]] = Field(default=None, description="Java 侧召回好的长期记忆（v0.1.0 暂未用到）")


class ChatCompleteRequest(BaseModel):
    """非流式 AI 调用（事件提取 / 记忆提取 / 摘要等一次性输出场景）"""
    user_id: int
    task_type: str = Field(..., description="chat_complete / event_extract / memory_extract / daily_summary")
    prompt: str
    messages: list[dict] = Field(default_factory=list)


class CancelRequest(BaseModel):
    turn_id: str


# ============ 路由 ============

@app.get("/health", tags=["运维"])
async def health_check():
    """健康检查（K8s 探针 / Docker compose healthcheck 用）"""
    return {
        "status": "ok",
        "service": settings.app_name,
        "version": settings.app_version,
        "env": settings.python_env,
    }


@app.post(
    "/internal/ai/chat/stream",
    dependencies=[Depends(verify_internal_key)],
    tags=["AI 网关"],
)
async def chat_stream(req: ChatStreamRequest):
    """
    流式对话（Java → Python SSE → Java 转发 → 小程序）

    v0.1.0 行为：逐字输出一段固定的 Mock 回复。
    v0.2.0 替换：LangChain ChatChain，Prompt 组装 + LLM streaming + SSE 转发。
    """
    mock_reply = (
        f"小记收到啦～你说的「{req.content[:20]}」我记下了。"
        f"今天还有什么想聊聊的吗？😊"
    )

    async def generate():
        """SSE 事件生成器 —— 每个字符一条 data: {...}\n\n"""
        try:
            for char in mock_reply:
                yield f"data: {json.dumps({'content': char})}\n\n"
                await asyncio.sleep(0.04)  # 40ms 打字间隔 → 约 25 字/秒
            # 结束标记
            yield f"data: {json.dumps({'done': True})}\n\n"
        except asyncio.CancelledError:
            # Java 侧调用 /cancel 后任务被取消，正常退出
            yield f"data: {json.dumps({'cancelled': True})}\n\n"

    return StreamingResponse(
        generate(),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "X-Accel-Buffering": "no",  # 让 Nginx 不要缓冲 SSE
        },
    )


@app.post(
    "/internal/ai/chat/complete",
    dependencies=[Depends(verify_internal_key)],
    tags=["AI 网关"],
)
async def chat_complete(req: ChatCompleteRequest):
    """
    非流式 AI 调用（一次性返回完整 JSON）。

    适用场景：事件提取、记忆提取、摘要生成、日记生成等 —— 这些任务
    不需要流式展示给用户，Java 侧触发后等完整结果即可。

    v0.1.0 行为：返回 Mock 结果。
    v0.2.0 替换：按 req.task_type 路由到对应 LangChain 链路。
    """
    mock_result_by_task = {
        "event_extract": [
            {
                "event_type": "work",
                "event_name": "日常工作",
                "emotion": "calm",
                "summary": "处理了一些工作事务。",
            }
        ],
        "memory_extract": [],
        "daily_summary": {
            "summary": "今天过得很充实。",
            "mood": "calm",
        },
        "chat_complete": {"reply": f"[mock] 已处理 {len(req.messages)} 条消息"},
    }

    result = mock_result_by_task.get(req.task_type, {"reply": f"[mock] task_type={req.task_type}"})
    return {"task_type": req.task_type, "result": result}


@app.post(
    "/internal/ai/cancel",
    dependencies=[Depends(verify_internal_key)],
    tags=["AI 网关"],
)
async def cancel_stream(req: CancelRequest):
    """
    取消正在进行的流式生成（Java 侧收到小程序断连/取消后调）。

    Python 侧维护 _active_stream_tasks 字典，收到 cancel 后把
    对应 asyncio.Task 取消掉，避免继续白白消耗 token。
    """
    task = _active_stream_tasks.pop(req.turn_id, None)
    if task and not task.done():
        task.cancel()
        cancelled = True
    else:
        cancelled = False  # 任务已经结束或不存在

    return {"turn_id": req.turn_id, "cancelled": cancelled}


# ============ 启动事件 ============

@app.on_event("startup")
async def on_startup():
    print(f"[DayLive AI] {settings.app_name} v{settings.app_version} 启动于端口 {settings.port}")
    print(f"http://localhost:{settings.port}/docs")


if __name__ == "__main__":
    # 直接 python app/main.py 也能跑（开发用）
    import uvicorn
    uvicorn.run("app.main:app", host="0.0.0.0", port=settings.port, reload=True)
