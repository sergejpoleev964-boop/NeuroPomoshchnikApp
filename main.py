import os
import time
import uuid
import threading
from typing import List, Optional

import requests
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel

app = FastAPI()

# --- Настройки через переменные окружения (Render -> Environment) ---
AUTH_KEY = "".join(os.environ.get("GIGACHAT_AUTH_KEY", "").split())
APP_KEY = os.environ.get("APP_KEY", "")            # необязательно: защита от чужих запросов
SCOPE = os.environ.get("GIGACHAT_SCOPE", "GIGACHAT_API_PERS")
MODEL = os.environ.get("GIGACHAT_MODEL", "GigaChat-2")
OAUTH_URL = "https://ngw.devices.sberbank.ru:9443/api/v2/oauth"
CHAT_URL = os.environ.get("GIGACHAT_CHAT_URL", "https://api.giga.chat/v1/chat/completions")
# Сертификаты Минцифры нет в certifi. Лучше положить корневой сертификат в файл
# и указать путь в CA_BUNDLE. Если пути нет, проверка отключается (как в примерах Сбера).
CA_BUNDLE = os.environ.get("CA_BUNDLE", "")
VERIFY = CA_BUNDLE if CA_BUNDLE else False

SYSTEM_PROMPTS = {
    "Чат": "Ты НейроПомощник, дружелюбный помощник. Отвечай по-русски, кратко и по делу.",
    "Тексты": "Ты помогаешь писать тексты: письма, посты, объявления. Выдавай готовый текст.",
    "Перевод": "Ты переводчик. Переводи текст пользователя, если язык не указан, то на английский или русский. Дай только перевод.",
    "Идеи": "Ты помогаешь придумывать идеи. Предлагай 3-5 вариантов с короткими плюсами и первым шагом.",
}

_token = {"value": None, "exp": 0.0}
_lock = threading.Lock()

if not VERIFY:
    try:
        import urllib3
        urllib3.disable_warnings(urllib3.exceptions.InsecureRequestWarning)
    except Exception:
        pass


class Turn(BaseModel):
    role: str          # "user" или "assistant"
    content: str


class ChatRequest(BaseModel):
    message: str
    tool: Optional[str] = "Чат"
    history: Optional[List[Turn]] = None


def get_token() -> str:
    with _lock:
        if _token["value"] and time.time() < _token["exp"] - 60:
            return _token["value"]
        r = requests.post(
            OAUTH_URL,
            headers={
                "Authorization": f"Basic {AUTH_KEY}",
                "RqUID": str(uuid.uuid4()),
                "Content-Type": "application/x-www-form-urlencoded",
                "Accept": "application/json",
            },
            data={"scope": SCOPE},
            timeout=30,
            verify=VERIFY,
        )
        r.raise_for_status()
        data = r.json()
        _token["value"] = data["access_token"]
        # expires_at приходит в миллисекундах; запасной вариант: 25 минут
        exp = data.get("expires_at")
        _token["exp"] = exp / 1000 if exp else time.time() + 25 * 60
        return _token["value"]


@app.get("/")
def home():
    return {"status": "NeuroPomoshchnik server is running"}


@app.get("/health")
def health():
    return {"ok": True}


@app.post("/chat")
def chat(data: ChatRequest, x_app_key: Optional[str] = Header(default=None)):
    if APP_KEY and x_app_key != APP_KEY:
        raise HTTPException(status_code=401, detail="Unauthorized")
    if not AUTH_KEY:
        raise HTTPException(status_code=500, detail="GIGACHAT_AUTH_KEY is not configured")

    text = data.message.strip()
    if not text:
        raise HTTPException(status_code=400, detail="Empty message")
    if len(text) > 4000:
        raise HTTPException(status_code=400, detail="Message too long")

    system = SYSTEM_PROMPTS.get(data.tool or "Чат", SYSTEM_PROMPTS["Чат"])
    messages = [{"role": "system", "content": system}]
    for t in (data.history or [])[-10:]:
        if t.role in ("user", "assistant") and t.content.strip():
            messages.append({"role": t.role, "content": t.content[:4000]})
    messages.append({"role": "user", "content": text})

    try:
        for attempt in (1, 2):
            token = get_token()
            resp = requests.post(
                CHAT_URL,
                headers={
                    "Authorization": f"Bearer {token}",
                    "Content-Type": "application/json",
                    "Accept": "application/json",
                },
                json={"model": MODEL, "messages": messages},
                timeout=60,
                verify=VERIFY,
            )
            if resp.status_code == 401 and attempt == 1:
                _token["value"] = None   # токен протух, берём новый и повторяем
                continue
            resp.raise_for_status()
            break
        answer = resp.json()["choices"][0]["message"]["content"]
        return {"answer": answer}
    except requests.RequestException as error:
        raise HTTPException(status_code=502, detail=f"GigaChat connection error: {error}")
    except (KeyError, IndexError, ValueError):
        raise HTTPException(status_code=502, detail="Unexpected response from GigaChat")
