import logging

from fastapi import BackgroundTasks, FastAPI, HTTPException, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse

from app.config import get_settings
from app.schemas import JobAcceptedResponse, JobRunRequest, JobStopRequest
from app.services.sentiment_analysis_service import SentimentAnalysisService
from app.services.source_sync_service import SourceSyncService, StopRegistry

settings = get_settings()
stop_registry = StopRegistry()
source_sync_service = SourceSyncService(settings, stop_registry)
sentiment_analysis_service = SentimentAnalysisService(settings, stop_registry)
logger = logging.getLogger("movie-etl")

app = FastAPI(
    title="MovieDataAnalysis ETL Service",
    version="0.1.0",
)


@app.exception_handler(RequestValidationError)
async def validation_exception_handler(request: Request, exception: RequestValidationError) -> JSONResponse:
    body = await request.body()
    logger.warning(
        "Request validation failed path=%s errors=%s body=%s",
        request.url.path,
        exception.errors(),
        body.decode("utf-8", errors="replace")[:2000],
    )
    return JSONResponse(status_code=422, content={"detail": exception.errors()})


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}


@app.post("/jobs/run", response_model=JobAcceptedResponse)
def run_job(request: JobRunRequest, background_tasks: BackgroundTasks) -> JobAcceptedResponse:
    if request.jobType == "SOURCE_SYNC":
        background_tasks.add_task(source_sync_service.run, request)
        return JobAcceptedResponse(
            accepted=True,
            jobId=request.jobId,
            runId=request.runId,
            message="SOURCE_SYNC job accepted",
        )

    if request.jobType == "ETL" and request.payload.get("etlJobType") == "SENTIMENT_ANALYSIS":
        background_tasks.add_task(sentiment_analysis_service.run, request)
        return JobAcceptedResponse(
            accepted=True,
            jobId=request.jobId,
            runId=request.runId,
            message="SENTIMENT_ANALYSIS job accepted",
        )

    raise HTTPException(status_code=400, detail="Unsupported jobType")


@app.post("/jobs/stop", response_model=JobAcceptedResponse)
def stop_job(request: JobStopRequest) -> JobAcceptedResponse:
    if request.jobType not in {"SOURCE_SYNC", "ETL"}:
        raise HTTPException(status_code=400, detail="Unsupported jobType")

    stop_registry.request_stop(request.jobId, request.runId)
    return JobAcceptedResponse(
        accepted=True,
        jobId=request.jobId,
        runId=request.runId,
        message=f"{request.jobType} stop requested",
    )
