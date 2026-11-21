from fastapi import FastAPI,Depends
from fastapi.responses import StreamingResponse
from app.api.deps import verify_internal_key
import json
import logging
from app.models.request.chat import ChatStreamRequest
from app.core.chains.chat_chain import stream_reply
from app.models.request.diary import DiaryGenerateRequest
from app.core.chains.diary_chain import generate_diary
from app.models.request.event import EventExtractRequest
from app.core.chains.event_chain import extract_events
app = FastAPI(title = "DayLive AI Service")
logger = logging.getLogger(__name__)

# cd D:\DayLive\daylive-python-ai
# .\.venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8081 --reload
@app.get("/health")
def health():
    return {"status": "ok","service":"daylive-ai"}

# 调试用接口
# @app.post("/debug/echo")
# def debug_echo(req:ChatStreamRequest):
#     return req

# dependencies这里添加了verify_internal_key依赖，只有通过verify_internal_key方法验证的请求才能访问chat_stream接口
@app.post("/internal/ai/chat/stream",dependencies=[Depends(verify_internal_key)])
async def chat_stream(req:ChatStreamRequest):
    return StreamingResponse(
        event_stream(req),
        media_type="text/event-stream",
        headers={
            "Cache-control":"no-cache",
            "X-Accel-Buffering":"no"
        },
    )


# event_stream
async def event_stream(req: ChatStreamRequest):
    try:
        async for piece in stream_reply(req):
            payload = json.dumps({"content":piece},ensure_ascii=False)
            yield f"data: {payload}\n\n"
    except Exception:
        logger.exception("AI流式生成失败")
        yield 'data: {"error":"AI服务暂时不可用"}\n\n'

@app.post("/internal/ai/diary/generate",dependencies=[Depends(verify_internal_key)])
async def diary_generate(req:DiaryGenerateRequest):
    return await generate_diary(req)

@app.post("/internal/ai/chat/complete",dependencies=[Depends(verify_internal_key)])
async def chat_complete(req:EventExtractRequest):
    return await extract_events(req)