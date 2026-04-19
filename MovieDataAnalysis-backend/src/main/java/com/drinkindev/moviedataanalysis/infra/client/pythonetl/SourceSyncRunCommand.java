package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

import java.util.Map;

public record SourceSyncRunCommand(
        Long jobId,
        String runId,
        String traceId,
        String callbackUrl,
        Map<String, Object> payload
) {
}
