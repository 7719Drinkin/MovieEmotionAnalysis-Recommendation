package com.drinkindev.moviedataanalysis.module.task.vo;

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
public class JobLogVO {

    private Long logId;

    private String runId;

    private String traceId;

    private Integer stepNo;

    private String logLevel;

    private String message;

    private String contextJson;

    private LocalDateTime createdAt;
}
