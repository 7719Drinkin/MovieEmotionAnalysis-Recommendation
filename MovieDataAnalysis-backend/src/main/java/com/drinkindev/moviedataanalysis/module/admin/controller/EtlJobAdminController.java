package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.EtlJobCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.EtlJobRunRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.EtlJobService;
import com.drinkindev.moviedataanalysis.module.admin.vo.EtlJobDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.EtlJobVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.JobSubmitVO;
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
@RequestMapping("/api/v1/admin/etl-jobs")
public class EtlJobAdminController {

    private final EtlJobService etlJobService;

    @GetMapping
    public ApiResponse<PageResponse<EtlJobVO>> pageJobs(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(etlJobService.pageJobs(status, jobType, pageNo, pageSize));
    }

    @PostMapping
    public ApiResponse<JobSubmitVO> createAndRunJob(@Valid @RequestBody EtlJobCreateRequest request) {
        return ApiResponse.success(etlJobService.createAndRunJob(request));
    }

    @GetMapping("/{jobId}")
    public ApiResponse<EtlJobDetailVO> getJobDetail(@PathVariable Long jobId) {
        return ApiResponse.success(etlJobService.getJobDetail(jobId));
    }

    @PostMapping("/{jobId}/run")
    public ApiResponse<JobSubmitVO> runJob(
            @PathVariable Long jobId,
            @RequestBody(required = false) EtlJobRunRequest request) {
        return ApiResponse.success(etlJobService.runJob(jobId, request));
    }

    @PostMapping("/{jobId}/retry")
    public ApiResponse<JobSubmitVO> retryJob(@PathVariable Long jobId) {
        return ApiResponse.success(etlJobService.retryJob(jobId));
    }

    @PostMapping("/{jobId}/stop")
    public ApiResponse<Void> stopJob(@PathVariable Long jobId) {
        etlJobService.stopJob(jobId);
        return ApiResponse.success();
    }

    @GetMapping("/{jobId}/logs")
    public ApiResponse<PageResponse<JobLogVO>> pageLogs(
            @PathVariable Long jobId,
            @RequestParam(required = false) String runId,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(etlJobService.pageLogs(jobId, runId, pageNo, pageSize));
    }
}
