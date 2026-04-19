import hashlib
import hmac
import json
import time
from typing import Any

import httpx

from app.config import Settings


class CallbackClient:
    def __init__(self, settings: Settings) -> None:
        self._settings = settings

    def post(self, callback_path: str, trace_id: str, payload: dict[str, Any]) -> None:
        body = json.dumps(payload, ensure_ascii=False, separators=(",", ":"), default=str).encode("utf-8")
        url = self._settings.backend_base_url.rstrip("/") + callback_path
        headers = {
            "Content-Type": "application/json",
            "X-Internal-App": "python-etl",
            "X-Trace-Id": trace_id,
        }
        if self._settings.callback_secret:
            timestamp = str(int(time.time()))
            headers["X-Timestamp"] = timestamp
            headers["X-Signature"] = self._sign(timestamp, "POST", callback_path, body)

        with httpx.Client(timeout=30.0) as client:
            response = client.post(url, content=body, headers=headers)
            response.raise_for_status()

    def _sign(self, timestamp: str, method: str, path: str, body: bytes) -> str:
        body_hash = hashlib.sha256(body).hexdigest()
        payload = f"{timestamp}\n{method}\n{path}\n{body_hash}".encode("utf-8")
        return hmac.new(
            self._settings.callback_secret.encode("utf-8"),
            payload,
            hashlib.sha256,
        ).hexdigest()
