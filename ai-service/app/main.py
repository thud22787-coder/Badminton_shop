"""
AI Service — FastAPI, phục vụ RAG cho chatbot của Badminton Shop.

KHÔNG public ra internet: chỉ gateway Spring Boot gọi vào (ADR-006). Vì vậy ở đây không có
xác thực người dùng — quyền truy cập phiên chat do gateway kiểm soát.
"""
import logging
import os
from pathlib import Path

from fastapi import FastAPI
from fastapi.responses import JSONResponse

from .config import load_settings
from .llm import generate_answer
from .schemas import AnswerRequest, AnswerResponse

logging.basicConfig(
    level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s - %(message)s"
)
log = logging.getLogger("ai-service")


def _load_dotenv() -> None:
    """
    Nạp ai-service/.env khi chạy trực tiếp bằng uvicorn (chạy qua Docker thì compose đã truyền
    env sẵn). Tự làm thay vì kéo thêm python-dotenv cho một việc nhỏ.
    """
    env_file = Path(__file__).resolve().parent.parent / ".env"
    if not env_file.exists():
        return
    for line in env_file.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        os.environ.setdefault(key.strip(), value.strip())


_load_dotenv()
settings = load_settings()

app = FastAPI(title="Badminton Shop AI Service", version="1.0.0")

if settings.mock_llm:
    log.warning(
        "Chạy ở CHẾ ĐỘ MOCK: chưa có OPENAI_API_KEY nên câu trả lời là mẫu cứng, không phải AI."
    )


@app.get("/health")
def health() -> dict:
    """Cho compose/healthcheck và để kiểm tra nhanh service có sống không."""
    return {
        "status": "ok",
        "model": settings.openai_model,
        "mockLlm": settings.mock_llm,
    }


@app.post("/api/v1/rag/answer", response_model=AnswerResponse)
def rag_answer(request: AnswerRequest) -> AnswerResponse:
    """
    Endpoint duy nhất gateway gọi (ADR-018).

    Lỗi được trả về dạng 503 kèm thông báo — gateway đã quy mọi lỗi HTTP về
    SERVICE_UNAVAILABLE nên client sẽ thấy "trợ lý tạm thời không dùng được", không phải 500.
    """
    message = (request.message or "").strip()
    if not message:
        return AnswerResponse(answer="Bạn muốn hỏi shop điều gì ạ?", productIds=[])

    try:
        answer, product_ids, token_usage = generate_answer(settings, message, request.history)
    except Exception:
        log.exception("Không tạo được câu trả lời, sessionId=%s", request.sessionId)
        return JSONResponse(
            status_code=503,
            content={"detail": "AI Service không xử lý được yêu cầu"},
        )

    if not answer:
        log.error("Model trả về câu trả lời rỗng, sessionId=%s", request.sessionId)
        return JSONResponse(
            status_code=503, content={"detail": "AI Service trả về câu trả lời rỗng"}
        )

    log.info(
        "Đã trả lời sessionId=%s, %d sản phẩm, %s token",
        request.sessionId,
        len(product_ids),
        token_usage,
    )
    return AnswerResponse(answer=answer, productIds=product_ids, tokenUsage=token_usage)
