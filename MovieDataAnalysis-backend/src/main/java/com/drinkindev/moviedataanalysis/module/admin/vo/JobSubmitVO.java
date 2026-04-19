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
public class JobSubmitVO {

    private Long jobId;

    private String runId;

    private String status;

    private String traceId;

    private LocalDateTime acceptedAt;

    private String message;
}
