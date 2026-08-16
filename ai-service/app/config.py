"""Cấu hình AI Service — đọc toàn bộ từ biến môi trường, không hardcode secret."""
import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    # --- LLM ---
    openai_api_key: str
    openai_model: str
    # Bật khi chưa có API key: trả lời bằng chính kết quả truy hồi, không gọi LLM.
    # Giữ cho toàn bộ luồng (gateway -> retrieval -> response) chạy và test được.
    mock_llm: bool

    # --- MySQL (dùng chung DB với Spring Boot, chỉ ĐỌC) ---
    db_host: str
    db_port: int
    db_name: str
    db_user: str
    db_password: str

    # Số sản phẩm tối đa đính kèm 1 câu trả lời.
    max_products: int
    # Chặn vòng lặp tool-calling chạy mãi nếu model cứ gọi search.
    max_tool_rounds: int


def _bool_env(name: str, default: str = "false") -> bool:
    return os.getenv(name, default).strip().lower() in {"1", "true", "yes"}


def load_settings() -> Settings:
    api_key = os.getenv("OPENAI_API_KEY", "").strip()
    # Không có key thì tự động chạy chế độ mock thay vì chết lúc khởi động — nhờ vậy
    # người khác clone repo vẫn dựng được service để xem luồng hoạt động.
    mock = _bool_env("MOCK_LLM") or not api_key

    return Settings(
        openai_api_key=api_key,
        openai_model=os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
        mock_llm=mock,
        db_host=os.getenv("DB_HOST", "localhost"),
        db_port=int(os.getenv("DB_PORT", "3307")),
        db_name=os.getenv("DB_NAME", "badminton_shop"),
        db_user=os.getenv("DB_USER", "root"),
        db_password=os.getenv("DB_PASSWORD", "secret"),
        max_products=int(os.getenv("MAX_PRODUCTS", "4")),
        max_tool_rounds=int(os.getenv("MAX_TOOL_ROUNDS", "3")),
    )
