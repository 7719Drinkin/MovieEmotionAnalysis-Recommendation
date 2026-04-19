package com.drinkindev.moviedataanalysis.module.admin.vo;

import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SourceSyncJobVO {

    private Long jobId;

    private String jobName;

    private String runId;

    private String sourceName;

    private String status;

    private Integer progress;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;
}
