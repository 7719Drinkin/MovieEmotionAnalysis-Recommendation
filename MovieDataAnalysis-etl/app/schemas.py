from typing import Any

from pydantic import BaseModel, Field


class JobRunRequest(BaseModel):
    jobType: str
    jobId: int
    runId: str
    traceId: str
    operatorUserId: int | None = None
    callbackUrl: str
    payload: dict[str, Any] = Field(default_factory=dict)


class JobStopRequest(BaseModel):
    jobType: str
    jobId: int
    runId: str
    traceId: str


class JobAcceptedResponse(BaseModel):
    accepted: bool
    jobId: int
    runId: str
    message: str
