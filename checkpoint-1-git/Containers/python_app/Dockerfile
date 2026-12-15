# Python-приложение на Flask читает данные, которые записало Java-приложение.
FROM python:3.12-slim

WORKDIR /app

# Сначала зависимости — так слой кэшируется при изменении только кода
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app.py .

# Запускаем не от root
RUN useradd --create-home --shell /usr/sbin/nologin app
USER app

EXPOSE 5000

CMD ["python", "app.py"]
