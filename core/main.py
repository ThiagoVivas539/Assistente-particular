import os
import secrets
from pathlib import Path

from fastapi import FastAPI, Header, HTTPException

BASE_DIR = Path(__file__).resolve().parent.parent
TOKEN_FILE = BASE_DIR / "config" / "api_token"

API_TOKEN = TOKEN_FILE.read_text().strip()

app = FastAPI(
    title="Assistente Particular",
    version="0.1.0"
)

def autenticar(authorization: str | None):
    if not authorization:
        raise HTTPException(status_code=401, detail="Acesso não autorizado")

    esquema, _, token = authorization.partition(" ")

    if esquema.lower() != "bearer" or not secrets.compare_digest(token, API_TOKEN):
        raise HTTPException(status_code=401, detail="Acesso não autorizado")

@app.get("/health")
def health():
    return {
        "status": "online",
        "sistema": "Assistente Particular",
        "versao": "0.1.0"
    }

@app.get("/private/status")
def private_status(authorization: str | None = Header(default=None)):
    autenticar(authorization)
    return {
        "autenticacao": "validada",
        "nucleo": "operacional",
        "mensagem": "Conexão autorizada"
    }
