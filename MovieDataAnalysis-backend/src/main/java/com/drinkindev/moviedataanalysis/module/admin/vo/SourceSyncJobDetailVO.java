package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.drinkindev.moviedataanalysis.module.task.vo.JobLogVO;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SourceSyncJobDetailVO {

    private Long jobId;

    private String jobName;

    private String runId;

    private String sourceName;

    private String status;

    private Integer progress;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private String traceId;

    private String syncMode;

    private Integer batchSize;

    private Integer priority;

    private String taskRemark;

    private Integer successCount;

    private Integer failedCount;

    private String errorCode;

    private String errorMessage;

    private Long createdBy;

    @Builder.Default
    private List<JobLogVO> logsPreview = Collections.emptyList();
}
