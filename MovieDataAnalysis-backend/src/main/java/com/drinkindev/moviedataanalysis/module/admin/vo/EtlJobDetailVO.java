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
public class EtlJobDetailVO {

    private Long jobId;

    private Long parentJobId;

    private String jobName;

    private String runId;

    private String traceId;

    private String jobType;

    private String sourcePath;

    private String targetTable;

    private String etlConfigJson;

    private String status;

    private String errorCode;

    private String runMode;

    private Integer stepCount;

    private Integer successCount;

    private Integer failedCount;

    private String qualityReportJson;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    @Builder.Default
    private List<JobLogVO> logsPreview = Collections.emptyList();
}
