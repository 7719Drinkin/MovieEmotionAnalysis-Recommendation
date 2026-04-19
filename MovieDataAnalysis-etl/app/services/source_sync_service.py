import json
import threading
from datetime import datetime
from typing import Any

from pymysql.connections import Connection

from app.callback_client import CallbackClient
from app.config import Settings
from app.db import open_connection
from app.repository import MovieRepository
from app.schemas import JobRunRequest
from app.tmdb_client import TmdbClient


class StopRegistry:
    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._stops: set[tuple[int, str]] = set()

    def request_stop(self, job_id: int, run_id: str) -> None:
        with self._lock:
            self._stops.add((job_id, run_id))

    def should_stop(self, job_id: int, run_id: str) -> bool:
        with self._lock:
            return (job_id, run_id) in self._stops

    def clear(self, job_id: int, run_id: str) -> None:
        with self._lock:
            self._stops.discard((job_id, run_id))


class SourceSyncService:
    def __init__(self, settings: Settings, stop_registry: StopRegistry) -> None:
        self._settings = settings
        self._stop_registry = stop_registry
        self._callback = CallbackClient(settings)
        self._tmdb = TmdbClient(settings)
        self._repository = MovieRepository(settings)

    def run(self, request: JobRunRequest) -> None:
        connection: Connection | None = None
        synced_movies = 0
        synced_genres = 0
        try:
            self._callback_event(request, "ACCEPTED", "RUNNING", 5, "Python ETL accepted source sync job")
            payload = request.payload
            source_id = int(payload["sourceId"])
            language = payload.get("defaultLanguage") or self._settings.tmdb_default_language
            region = payload.get("defaultRegion") or self._settings.tmdb_default_region
            sync_config = self._parse_sync_config(payload.get("syncConfigJson"))

            connection = open_connection(self._settings)
            genres = self._sync_genres(connection, language)
            synced_genres = len(genres)
            connection.commit()
            self._callback_event(
                request,
                "PROGRESS",
                "RUNNING",
                20,
                f"Synced {synced_genres} TMDb genres",
                success_count=synced_genres,
            )

            if self._stop_registry.should_stop(request.jobId, request.runId):
                self._finish_stopped(request, 20, synced_movies, synced_genres)
                return

            page_limit = self._resolve_page_limit(sync_config)
            batch_size = int(payload.get("batchSize") or 100)
            synced_movies = self._sync_popular_movies(
                connection,
                request,
                source_id,
                language,
                region,
                page_limit,
                batch_size,
            )
            connection.commit()

            if self._stop_registry.should_stop(request.jobId, request.runId):
                self._finish_stopped(request, 95, synced_movies, synced_genres)
                return

            self._callback_event(
                request,
                "RESULT",
                "SUCCESS",
                100,
                f"Source sync completed: genres={synced_genres}, movies={synced_movies}",
                success_count=synced_genres + synced_movies,
                result_json={
                    "syncedGenres": synced_genres,
                    "syncedMovies": synced_movies,
                    "finishedAt": datetime.now().isoformat(),
                },
            )
        except Exception as exc:
            if connection is not None:
                connection.rollback()
            self._callback_event(
                request,
                "RESULT",
                "FAILED",
                None,
                f"Source sync failed: {exc}",
                log_level="ERROR",
                error_code="INTEGRATION_001",
                failed_count=1,
            )
        finally:
            if connection is not None:
                connection.close()
            self._stop_registry.clear(request.jobId, request.runId)

    def _sync_genres(self, connection: Connection, language: str) -> list[dict[str, Any]]:
        response = self._tmdb.get("/genre/movie/list", {"language": language})
        genres = response.get("genres") or []
        self._repository.upsert_genres(connection, genres)
        return genres

    def _sync_popular_movies(
            self,
            connection: Connection,
            request: JobRunRequest,
            source_id: int,
            language: str,
            region: str,
            page_limit: int,
            batch_size: int) -> int:
        synced_movies = 0
        target_count = max(1, batch_size)
        for page in range(1, page_limit + 1):
            if self._stop_registry.should_stop(request.jobId, request.runId) or synced_movies >= target_count:
                break

            page_data = self._tmdb.get("/movie/popular", {
                "language": language,
                "region": region,
                "page": page,
            })
            for item in page_data.get("results") or []:
                if self._stop_registry.should_stop(request.jobId, request.runId) or synced_movies >= target_count:
                    break

                movie_id = int(item["id"])
                detail = self._tmdb.get(f"/movie/{movie_id}", {"language": language})
                self._repository.upsert_movie(connection, source_id, detail)
                self._repository.upsert_movie_genres(connection, movie_id, detail.get("genres") or [])
                credits = self._tmdb.get(f"/movie/{movie_id}/credits")
                self._repository.upsert_credits(connection, movie_id, credits)
                images = self._tmdb.get(f"/movie/{movie_id}/images", {
                    "include_image_language": f"{language},null",
                })
                self._repository.upsert_movie_media(connection, movie_id, images)
                keywords = self._tmdb.get(f"/movie/{movie_id}/keywords")
                self._repository.upsert_keywords(connection, movie_id, keywords)
                synced_movies += 1

            progress = min(95, 20 + int(75 * min(synced_movies, target_count) / target_count))
            self._callback_event(
                request,
                "PROGRESS",
                "RUNNING",
                progress,
                f"Synced popular movie page {page}, movieCount={synced_movies}",
                success_count=synced_movies,
            )

        return synced_movies

    def _callback_event(
            self,
            request: JobRunRequest,
            event_type: str,
            status: str,
            progress: int | None,
            message: str,
            log_level: str = "INFO",
            error_code: str | None = None,
            success_count: int | None = None,
            failed_count: int | None = None,
            result_json: dict[str, Any] | None = None) -> None:
        payload = {
            "runId": request.runId,
            "traceId": request.traceId,
            "eventType": event_type,
            "status": status,
            "progress": progress,
            "message": message,
            "logLevel": log_level,
            "errorCode": error_code,
            "successCount": success_count,
            "failedCount": failed_count,
            "resultJson": json.dumps(result_json, ensure_ascii=False) if result_json else None,
            "finishedAt": datetime.now().isoformat() if event_type == "RESULT" else None,
        }
        self._callback.post(request.callbackUrl, request.traceId, payload)

    def _finish_stopped(self, request: JobRunRequest, progress: int, synced_movies: int, synced_genres: int) -> None:
        self._callback_event(
            request,
            "RESULT",
            "STOPPED",
            progress,
            f"Source sync stopped: genres={synced_genres}, movies={synced_movies}",
            success_count=synced_genres + synced_movies,
        )

    def _parse_sync_config(self, value: Any) -> dict[str, Any]:
        if not value:
            return {}
        if isinstance(value, dict):
            return value
        try:
            return json.loads(value)
        except json.JSONDecodeError:
            return {}

    def _resolve_page_limit(self, sync_config: dict[str, Any]) -> int:
        configured = int(sync_config.get("pageLimit") or self._settings.tmdb_max_pages)
        return max(1, min(configured, self._settings.tmdb_max_pages))
