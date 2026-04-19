package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

record PythonJobStopRequest(
        String jobType,
        Long jobId,
        String runId,
        String traceId
) {
}
