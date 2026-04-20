package com.drinkindev.moviedataanalysis.infra.client.pythonetl;

public record EtlStopCommand(
        Long jobId,
        String runId,
        String traceId
) {
}
