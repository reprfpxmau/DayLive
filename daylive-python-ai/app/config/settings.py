from pydantic_settings import BaseSettings,SettingsConfigDict

class Settings(BaseSettings):
    """应用配置 对应Spring中application.yml中的配置"""
    app_name: str = "DayLive AI Service"
    app_version: str = "0.1.0"
    internal_api_key : str = "dev-key-123"

    #Ollama配置
    ollama_base_url: str = "http://localhost:11434"
    ollama_model: str = "qwen2.5:7b"


    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )
settings = Settings()
