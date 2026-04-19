package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

import java.util.Map;

record PythonJobRunRequest(
        String jobType,
        Long jobId,
        String runId,
        String traceId,
        Long operatorUserId,
        String callbackUrl,
        Map<String, Object> payload
) {
}
