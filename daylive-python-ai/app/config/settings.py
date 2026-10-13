"""
DayLive Python AI 服务配置
===========================
使用 pydantic-settings 做类型安全的配置管理，支持 .env 文件和环境变量覆盖。
"""
from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    # ============ 基础 ============
    app_name: str = "DayLive Python AI Service"
    app_version: str = "0.1.0"
    port: int = 8081
    python_env: str = "dev"          # dev / test / prod

    # ============ 内网鉴权 ============
    # Java 侧调用所有 /internal/ai/** 接口时，Header 必须带 X-Internal-Key
    internal_api_key: str = "dev-key-123"

    # ============ 后续启用真实 AI 时填入 ============
    # dashscope_api_key: str = ""         # 阿里 DashScope（通义 + embedding）
    # kafka_bootstrap_servers: str = "localhost:9092"

    model_config = {
        "env_file": ".env",
        "env_file_encoding": "utf-8",
    }


settings = Settings()
