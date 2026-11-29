FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app app
COPY dados dados
ENV MODEL_DIR=/models
EXPOSE 8000
# Dois workers para atender a carga de classificacao (RNF01) sem bloquear em uma unica thread
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000", "--workers", "2"]
