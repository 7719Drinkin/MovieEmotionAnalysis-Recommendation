package com.drinkindev.moviedataanalysis.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class RunIdGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    public String sourceSyncRunId(long jobId) {
        return "sync-" + FORMATTER.format(LocalDateTime.now()) + "-" + jobId;
    }

    public String etlRunId(long jobId) {
        return "etl-" + FORMATTER.format(LocalDateTime.now()) + "-" + jobId;
    }
}
