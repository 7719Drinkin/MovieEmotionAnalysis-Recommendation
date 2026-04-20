package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

import java.util.Map;

public record EtlRunCommand(
        Long jobId,
        String runId,
        String traceId,
        String callbackUrl,
        Map<String, Object> payload
) {
}
