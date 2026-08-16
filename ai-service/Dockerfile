FROM python:3.12-slim

WORKDIR /app

# Cài phụ thuộc trước, tách khỏi mã nguồn để sửa code không phải cài lại từ đầu.
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app

EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
