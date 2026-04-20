package com.drinkindev.moviedataanalysis.module.task.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.admin.service.EtlJobService;
import com.drinkindev.moviedataanalysis.module.admin.service.SourceSyncJobService;
import com.drinkindev.moviedataanalysis.module.task.dto.TaskCallbackRequest;
import com.drinkindev.moviedataanalysis.module.task.security.TaskCallbackSignatureVerifier;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/task-callbacks")
public class InternalTaskCallbackController {

    private final SourceSyncJobService sourceSyncJobService;
    private final EtlJobService etlJobService;
    private final TaskCallbackSignatureVerifier signatureVerifier;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @PostMapping("/source-sync-jobs/{jobId}")
    public ApiResponse<Void> handleSourceSyncCallback(
            @PathVariable Long jobId,
            @RequestBody String rawBody,
            HttpServletRequest servletRequest) {
        signatureVerifier.verify(servletRequest, rawBody);
        sourceSyncJobService.handleSourceSyncCallback(jobId, parseRequest(rawBody));
        return ApiResponse.success();
    }

    @PostMapping("/etl-jobs/{jobId}")
    public ApiResponse<Void> handleEtlCallback(
            @PathVariable Long jobId,
            @RequestBody String rawBody,
            HttpServletRequest servletRequest) {
        signatureVerifier.verify(servletRequest, rawBody);
        etlJobService.handleEtlCallback(jobId, parseRequest(rawBody));
        return ApiResponse.success();
    }

    private TaskCallbackRequest parseRequest(String rawBody) {
        try {
            return objectMapper.readValue(rawBody, TaskCallbackRequest.class);
        } catch (JsonProcessingException exception) {
            throw new HttpMessageNotReadableException("Invalid task callback body", exception, null);
        }
    }
}
