"""
FastAPI 依赖（Dependencies）
=============================
/ 统一处理跨路由的公共逻辑：内网 API Key 校验等。
"""
from fastapi import Header, HTTPException, status
from app.config.settings import settings


async def verify_internal_key(
    x_internal_key: str = Header(..., description="Java 侧传入的内网鉴权 Key"),
) -> bool:
    """
    校验调用方是否持有合法的内网 API Key。

    所有 /internal/ai/** 路由都应声明：
        dependencies=[Depends(verify_internal_key)]
    """
    if x_internal_key != settings.internal_api_key:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid internal API key",
        )
    return True
