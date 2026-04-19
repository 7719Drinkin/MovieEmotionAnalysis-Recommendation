from fastapi import BackgroundTasks, FastAPI, HTTPException

from app.config import get_settings
from app.schemas import JobAcceptedResponse, JobRunRequest, JobStopRequest
from app.services.source_sync_service import SourceSyncService, StopRegistry

settings = get_settings()
stop_registry = StopRegistry()
source_sync_service = SourceSyncService(settings, stop_registry)

app = FastAPI(
    title="MovieDataAnalysis ETL Service",
    version="0.1.0",
)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}


@app.post("/jobs/run", response_model=JobAcceptedResponse)
def run_job(request: JobRunRequest, background_tasks: BackgroundTasks) -> JobAcceptedResponse:
    if request.jobType != "SOURCE_SYNC":
        raise HTTPException(status_code=400, detail="Unsupported jobType")

    background_tasks.add_task(source_sync_service.run, request)
    return JobAcceptedResponse(
        accepted=True,
        jobId=request.jobId,
        runId=request.runId,
        message="SOURCE_SYNC job accepted",
    )


@app.post("/jobs/stop", response_model=JobAcceptedResponse)
def stop_job(request: JobStopRequest) -> JobAcceptedResponse:
    if request.jobType != "SOURCE_SYNC":
        raise HTTPException(status_code=400, detail="Unsupported jobType")

    stop_registry.request_stop(request.jobId, request.runId)
    return JobAcceptedResponse(
        accepted=True,
        jobId=request.jobId,
        runId=request.runId,
        message="SOURCE_SYNC stop requested",
    )
