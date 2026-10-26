from fastapi import Header,HTTPException

from app.config.settings import settings

def verify_internal_key(x_internal_key:str | None = Header(None)) -> None:
    if not x_internal_key or x_internal_key != settings.internal_api_key:
        raise HTTPException(status_code=401,detail="invalid internal key")