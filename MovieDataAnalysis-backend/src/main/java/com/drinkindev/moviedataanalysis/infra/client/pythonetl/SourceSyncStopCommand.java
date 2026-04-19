package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

public record SourceSyncStopCommand(
        Long jobId,
        String runId,
        String traceId
) {
}
