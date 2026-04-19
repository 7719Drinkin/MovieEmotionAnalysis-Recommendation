package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

public record PythonJobStopRequest(
        String jobType,
        Long jobId,
        String runId,
        String traceId
) {
}
