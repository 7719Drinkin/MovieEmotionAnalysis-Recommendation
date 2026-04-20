import importlib.metadata
import json
from datetime import datetime
from typing import Any

from pymysql.connections import Connection

from app.callback_client import CallbackClient
from app.config import Settings
from app.db import open_connection
from app.repository import MovieRepository
from app.schemas import JobRunRequest
from app.services.source_sync_service import StopRegistry


class SentimentAnalysisService:
    MODEL_NAME = "SnowNLP"
    DEFAULT_BATCH_SIZE = 200
    MAX_BATCH_SIZE = 1000

    def __init__(self, settings: Settings, stop_registry: StopRegistry) -> None:
        self._settings = settings
        self._stop_registry = stop_registry
        self._callback = CallbackClient(settings)
        self._repository = MovieRepository(settings)

    def run(self, request: JobRunRequest) -> None:
        connection: Connection | None = None
        analyzed_count = 0
        failed_count = 0
        try:
            self._callback_event(request, "ACCEPTED", "RUNNING", 5, "Python ETL accepted sentiment analysis job")
            payload = request.payload or {}
            batch_size = self._resolve_batch_size(payload)
            force_reanalyze = bool(payload.get("forceReanalyze") or False)
            movie_id = self._resolve_movie_id(payload)

            connection = open_connection(self._settings)
            reviews = self._repository.select_reviews_for_sentiment(
                connection,
                batch_size,
                force_reanalyze,
                movie_id,
            )
            if not reviews:
                self._callback_event(
                    request,
                    "RESULT",
                    "SUCCESS",
                    100,
                    "No approved reviews require sentiment analysis",
                    success_count=0,
                    failed_count=0,
                    result_json={"analyzedReviews": 0, "finishedAt": datetime.now().isoformat()},
                )
                return

            self._ensure_model_available()
            self._callback_event(
                request,
                "PROGRESS",
                "RUNNING",
                15,
                f"Loaded {len(reviews)} approved reviews for sentiment analysis",
            )

            model_version = self._model_version()
            update_rows: list[tuple[Any, ...]] = []
            affected_movie_ids: list[int] = []
            for index, review in enumerate(reviews, start=1):
                if self._stop_registry.should_stop(request.jobId, request.runId):
                    self._finish_stopped(request, analyzed_count, failed_count)
                    connection.rollback()
                    return

                try:
                    score = self._score(review["content"])
                    label = self._label(score)
                    update_rows.append((
                        label,
                        round(score, 4),
                        self.MODEL_NAME,
                        model_version,
                        self._settings.tmdb_default_language,
                        int(review["id"]),
                    ))
                    affected_movie_ids.append(int(review["movie_id"]))
                    analyzed_count += 1
                except Exception:
                    failed_count += 1

                if index % 50 == 0 or index == len(reviews):
                    progress = 15 + int(75 * index / len(reviews))
                    self._callback_event(
                        request,
                        "PROGRESS",
                        "RUNNING",
                        progress,
                        f"Analyzed {index}/{len(reviews)} reviews",
                        success_count=analyzed_count,
                        failed_count=failed_count,
                    )

            self._repository.update_review_sentiments(connection, update_rows)
            self._repository.refresh_rating_summary_sentiment_counts(connection, affected_movie_ids)
            connection.commit()
            self._callback_event(
                request,
                "RESULT",
                "SUCCESS",
                100,
                f"Sentiment analysis completed: analyzed={analyzed_count}, failed={failed_count}",
                success_count=analyzed_count,
                failed_count=failed_count,
                result_json={
                    "analyzedReviews": analyzed_count,
                    "failedReviews": failed_count,
                    "modelName": self.MODEL_NAME,
                    "modelVersion": model_version,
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
                f"Sentiment analysis failed: {exc}",
                log_level="ERROR",
                error_code="ETL_001",
                success_count=analyzed_count,
                failed_count=max(1, failed_count),
            )
        finally:
            if connection is not None:
                connection.close()
            self._stop_registry.clear(request.jobId, request.runId)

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

    def _finish_stopped(self, request: JobRunRequest, analyzed_count: int, failed_count: int) -> None:
        self._callback_event(
            request,
            "RESULT",
            "STOPPED",
            None,
            f"Sentiment analysis stopped: analyzed={analyzed_count}, failed={failed_count}",
            success_count=analyzed_count,
            failed_count=failed_count,
        )

    def _score(self, content: str) -> float:
        from snownlp import SnowNLP

        return float(SnowNLP(content).sentiments)

    def _ensure_model_available(self) -> None:
        from snownlp import SnowNLP  # noqa: F401

    def _label(self, score: float) -> str:
        if score >= 0.6:
            return "POSITIVE"
        if score <= 0.4:
            return "NEGATIVE"
        return "NEUTRAL"

    def _model_version(self) -> str:
        try:
            return importlib.metadata.version("snownlp")
        except importlib.metadata.PackageNotFoundError:
            return "unknown"

    def _resolve_batch_size(self, payload: dict[str, Any]) -> int:
        configured = int(payload.get("batchSize") or self.DEFAULT_BATCH_SIZE)
        return max(1, min(configured, self.MAX_BATCH_SIZE))

    def _resolve_movie_id(self, payload: dict[str, Any]) -> int | None:
        value = payload.get("movieId")
        if value is None or str(value).strip() == "":
            return None
        return int(value)
