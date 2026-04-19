from typing import Any

import httpx

from app.config import Settings


class TmdbClient:
    def __init__(self, settings: Settings) -> None:
        self._settings = settings

    def get(self, path: str, params: dict[str, Any] | None = None) -> dict[str, Any]:
        if not self._settings.tmdb_api_key and not self._settings.tmdb_bearer_token:
            raise RuntimeError("TMDb credential is missing")

        request_params = dict(params or {})
        headers: dict[str, str] = {}
        if self._settings.tmdb_bearer_token:
            headers["Authorization"] = f"Bearer {self._settings.tmdb_bearer_token}"
        else:
            request_params["api_key"] = self._settings.tmdb_api_key

        url = self._settings.tmdb_base_url.rstrip("/") + "/" + path.lstrip("/")
        with httpx.Client(timeout=30.0) as client:
            response = client.get(url, params=request_params, headers=headers)
            response.raise_for_status()
            return response.json()
