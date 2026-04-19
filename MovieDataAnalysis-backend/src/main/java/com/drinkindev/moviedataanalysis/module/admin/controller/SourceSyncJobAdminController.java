package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.SourceSyncJobCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.SourceSyncJobService;
import com.drinkindev.moviedataanalysis.module.admin.vo.JobSubmitVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.SourceSyncJobDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.SourceSyncJobVO;
import com.drinkindev.moviedataanalysis.module.task.vo.JobLogVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/source-sync-jobs")
public class SourceSyncJobAdminController {

    private final SourceSyncJobService sourceSyncJobService;

    @GetMapping
    public ApiResponse<PageResponse<SourceSyncJobVO>> pageJobs(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(sourceSyncJobService.pageJobs(status, sourceId, pageNo, pageSize));
    }

    @PostMapping
    public ApiResponse<JobSubmitVO> createJob(@Valid @RequestBody SourceSyncJobCreateRequest request) {
        return ApiResponse.success(sourceSyncJobService.createJob(request));
    }

    @GetMapping("/{jobId}")
    public ApiResponse<SourceSyncJobDetailVO> getJobDetail(@PathVariable Long jobId) {
        return ApiResponse.success(sourceSyncJobService.getJobDetail(jobId));
    }

    @PostMapping("/{jobId}/stop")
    public ApiResponse<Void> stopJob(@PathVariable Long jobId) {
        sourceSyncJobService.stopJob(jobId);
        return ApiResponse.success();
    }

    @PostMapping("/{jobId}/retry")
    public ApiResponse<JobSubmitVO> retryJob(@PathVariable Long jobId) {
        return ApiResponse.success(sourceSyncJobService.retryJob(jobId));
    }

    @GetMapping("/{jobId}/logs")
    public ApiResponse<PageResponse<JobLogVO>> pageLogs(
            @PathVariable Long jobId,
            @RequestParam(required = false) String runId,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(sourceSyncJobService.pageLogs(jobId, runId, pageNo, pageSize));
    }
}
