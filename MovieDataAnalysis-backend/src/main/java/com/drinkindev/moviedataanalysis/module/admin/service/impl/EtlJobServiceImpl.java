package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.RunIdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.config.properties.PythonEtlProperties;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.DistributedLockService;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.infra.client.pythonetl.EtlRunCommand;
import com.drinkindev.moviedataanalysis.infra.client.pythonetl.EtlStopCommand;
import com.drinkindev.moviedataanalysis.infra.client.pythonetl.PythonEtlClient;
import com.drinkindev.moviedataanalysis.module.admin.dto.EtlJobCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.EtlJobRunRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.EtlJobEntity;
import com.drinkindev.moviedataanalysis.module.admin.mapper.EtlJobMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.EtlJobService;
import com.drinkindev.moviedataanalysis.module.admin.vo.EtlJobDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.EtlJobVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.JobSubmitVO;
import com.drinkindev.moviedataanalysis.module.task.dto.TaskCallbackRequest;
import com.drinkindev.moviedataanalysis.module.task.entity.TaskJobLogEntity;
import com.drinkindev.moviedataanalysis.module.task.mapper.TaskJobLogMapper;
import com.drinkindev.moviedataanalysis.module.task.vo.JobLogVO;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class EtlJobServiceImpl implements EtlJobService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_RUNNING = "RUNNING";
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_STOPPED = "STOPPED";
    private static final String JOB_TYPE_SENTIMENT_ANALYSIS = "SENTIMENT_ANALYSIS";
    private static final String RUN_MODE_MANUAL = "MANUAL";
    private static final String EVENT_TYPE_ACCEPTED = "ACCEPTED";
    private static final String EVENT_TYPE_RESULT = "RESULT";
    private static final String LOG_LEVEL_INFO = "INFO";
    private static final String LOG_LEVEL_ERROR = "ERROR";
    private static final int LOG_PREVIEW_SIZE = 10;

    private final EtlJobMapper etlJobMapper;
    private final TaskJobLogMapper taskJobLogMapper;
    private final IdGenerator idGenerator;
    private final RunIdGenerator runIdGenerator;
    private final DistributedLockService distributedLockService;
    private final CacheClient cacheClient;
    private final PythonEtlClient pythonEtlClient;
    private final PythonEtlProperties pythonEtlProperties;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EtlJobVO> pageJobs(String status, String jobType, Long pageNo, Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        String normalizedJobType = normalizeJobType(jobType);
        long total = etlJobMapper.countPage(status, normalizedJobType);
        List<EtlJobVO> records = etlJobMapper
                .selectPage(status, normalizedJobType, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public JobSubmitVO createAndRunJob(EtlJobCreateRequest request) {
        EtlJobEntity job = buildJob(request, null);
        etlJobMapper.insert(job);
        insertLog(job, 1, LOG_LEVEL_INFO, "ETL task created, ready to dispatch Python ETL", null);
        putProgress(job, "ETL task accepted");
        dispatchRunAfterCommit(job);
        return toSubmitVO(job, "ETL task created and will be dispatched after transaction commit");
    }

    @Override
    @Transactional(readOnly = true)
    public EtlJobDetailVO getJobDetail(Long jobId) {
        EtlJobEntity job = requireJob(jobId);
        List<JobLogVO> logsPreview = taskJobLogMapper
                .selectByJobRun(jobId, job.getRunId(), 0, LOG_PREVIEW_SIZE)
                .stream()
                .map(this::toLogVO)
                .toList();
        return toDetailVO(job, logsPreview);
    }

    @Override
    @Transactional
    public JobSubmitVO runJob(Long jobId, EtlJobRunRequest request) {
        EtlJobEntity oldJob = requireJob(jobId);
        if (STATUS_PENDING.equals(oldJob.getStatus()) || STATUS_RUNNING.equals(oldJob.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_002);
        }

        EtlJobCreateRequest createRequest = new EtlJobCreateRequest(
                oldJob.getJobName(),
                oldJob.getJobType(),
                oldJob.getSourcePath(),
                oldJob.getTargetTable(),
                oldJob.getEtlConfigJson(),
                request == null || request.runMode() == null ? RUN_MODE_MANUAL : request.runMode(),
                null,
                null,
                null);
        EtlJobEntity retryJob = buildJob(createRequest, oldJob.getId());
        etlJobMapper.insert(retryJob);
        insertLog(retryJob, 1, LOG_LEVEL_INFO, "ETL task rerun created from job " + oldJob.getId(), null);
        putProgress(retryJob, "ETL rerun task accepted");
        dispatchRunAfterCommit(retryJob);
        return toSubmitVO(retryJob, "ETL rerun task created and will be dispatched after transaction commit");
    }

    @Override
    @Transactional
    public JobSubmitVO retryJob(Long jobId) {
        return runJob(jobId, new EtlJobRunRequest(RUN_MODE_MANUAL));
    }

    @Override
    @Transactional
    public void stopJob(Long jobId) {
        EtlJobEntity job = requireJob(jobId);
        if (!STATUS_PENDING.equals(job.getStatus()) && !STATUS_RUNNING.equals(job.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_002);
        }

        LocalDateTime finishedAt = LocalDateTime.now();
        etlJobMapper.updateStatus(jobId, STATUS_STOPPED, null, finishedAt);
        job.setStatus(STATUS_STOPPED);
        job.setFinishedAt(finishedAt);
        insertLog(job, 99, LOG_LEVEL_INFO, "ETL task stopped by administrator", null);
        putProgress(job, "ETL task stopped");
        dispatchStopAfterCommit(job);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<JobLogVO> pageLogs(Long jobId, String runId, Long pageNo, Long pageSize) {
        requireJob(jobId);
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        long total = taskJobLogMapper.countByJobRun(jobId, runId);
        List<JobLogVO> records = taskJobLogMapper
                .selectByJobRun(jobId, runId, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toLogVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public void handleEtlCallback(Long jobId, TaskCallbackRequest request) {
        EtlJobEntity job = requireJob(jobId);
        if (request.runId() == null || !request.runId().equals(job.getRunId())) {
            throw new BusinessException(ErrorCode.TASK_004);
        }
        if (EVENT_TYPE_RESULT.equals(request.eventType()) && isTerminalStatus(job.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_006);
        }

        LocalDateTime now = LocalDateTime.now();
        String nextStatus = resolveCallbackStatus(job, request);
        LocalDateTime startedAt = EVENT_TYPE_ACCEPTED.equals(request.eventType()) ? now : null;
        LocalDateTime finishedAt = EVENT_TYPE_RESULT.equals(request.eventType())
                ? request.finishedAt() == null ? now : request.finishedAt()
                : null;
        etlJobMapper.updateFromCallback(
                jobId,
                nextStatus,
                request.stepNo(),
                request.successCount(),
                request.failedCount(),
                request.errorCode(),
                request.qualityReportJson(),
                startedAt,
                finishedAt);

        job.setStatus(nextStatus == null ? job.getStatus() : nextStatus);
        job.setStepCount(request.stepNo() == null ? job.getStepCount() : request.stepNo());
        job.setSuccessCount(request.successCount() == null ? job.getSuccessCount() : request.successCount());
        job.setFailedCount(request.failedCount() == null ? job.getFailedCount() : request.failedCount());
        job.setErrorCode(request.errorCode());
        job.setQualityReportJson(request.qualityReportJson());
        job.setStartedAt(startedAt == null ? job.getStartedAt() : startedAt);
        job.setFinishedAt(finishedAt);

        insertLog(job, request.stepNo(), resolveLogLevel(request), resolveLogMessage(request), resolveLogContext(request));
        putProgress(job, resolveLogMessage(request));
        if (EVENT_TYPE_RESULT.equals(request.eventType()) && STATUS_SUCCESS.equals(nextStatus)) {
            evictSentimentCaches();
        }
    }

    private EtlJobEntity buildJob(EtlJobCreateRequest request, Long parentJobId) {
        String jobType = normalizeJobType(request.jobType());
        if (!JOB_TYPE_SENTIMENT_ANALYSIS.equals(jobType)) {
            throw new BusinessException(ErrorCode.COMMON_001);
        }
        long jobId = idGenerator.nextId();
        LocalDateTime now = LocalDateTime.now();
        EtlJobEntity job = new EtlJobEntity();
        job.setId(jobId);
        job.setParentJobId(parentJobId);
        job.setJobName(request.jobName());
        job.setRunId(runIdGenerator.etlRunId(jobId));
        job.setTraceId(TraceIdContext.getTraceId());
        job.setJobType(jobType);
        job.setSourcePath(defaultString(request.sourcePath(), "movie_review"));
        job.setTargetTable(defaultString(request.targetTable(), "movie_review"));
        job.setEtlConfigJson(buildEtlConfigJson(request));
        job.setStatus(STATUS_PENDING);
        job.setRunMode(defaultString(request.runMode(), RUN_MODE_MANUAL));
        job.setStepCount(0);
        job.setSuccessCount(0);
        job.setFailedCount(0);
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return job;
    }

    private void dispatchRunAfterCommit(EtlJobEntity job) {
        runAfterCommit(() -> {
            try {
                pythonEtlClient.runEtlJob(new EtlRunCommand(
                        job.getId(),
                        job.getRunId(),
                        job.getTraceId(),
                        pythonEtlProperties.getCallbackPathPrefix() + "/etl-jobs/" + job.getId(),
                        buildPayload(job)));
                insertLog(job, 2, LOG_LEVEL_INFO, "ETL task dispatched to Python ETL", null);
            } catch (BusinessException exception) {
                LocalDateTime finishedAt = LocalDateTime.now();
                job.setStatus(STATUS_FAILED);
                job.setErrorCode(ErrorCode.INTEGRATION_002.getCode());
                job.setFinishedAt(finishedAt);
                etlJobMapper.updateStatus(job.getId(), STATUS_FAILED, ErrorCode.INTEGRATION_002.getCode(), finishedAt);
                insertLog(job, 2, LOG_LEVEL_ERROR, "ETL task dispatch failed: " + exception.getMessage(), null);
                putProgress(job, "ETL task dispatch failed");
            }
        });
    }

    private void dispatchStopAfterCommit(EtlJobEntity job) {
        runAfterCommit(() -> {
            try {
                pythonEtlClient.stopEtlJob(new EtlStopCommand(job.getId(), job.getRunId(), job.getTraceId()));
                insertLog(job, 100, LOG_LEVEL_INFO, "ETL stop command dispatched to Python ETL", null);
            } catch (BusinessException exception) {
                insertLog(job, 100, LOG_LEVEL_ERROR, "ETL stop command dispatch failed: " + exception.getMessage(), null);
            }
        });
    }

    private Map<String, Object> buildPayload(EtlJobEntity job) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("etlJobType", job.getJobType());
        payload.put("sourcePath", job.getSourcePath());
        payload.put("targetTable", job.getTargetTable());
        payload.put("runMode", job.getRunMode());
        payload.put("etlConfigJson", job.getEtlConfigJson());
        payload.putAll(parseKnownConfig(job.getEtlConfigJson()));
        return payload;
    }

    private Map<String, Object> parseKnownConfig(String etlConfigJson) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (etlConfigJson == null || etlConfigJson.isBlank()) {
            return payload;
        }
        if (etlConfigJson.contains("\"forceReanalyze\":true")) {
            payload.put("forceReanalyze", true);
        }
        Long movieId = extractLong(etlConfigJson, "movieId");
        if (movieId != null) {
            payload.put("movieId", movieId);
        }
        Long batchSize = extractLong(etlConfigJson, "batchSize");
        if (batchSize != null) {
            payload.put("batchSize", batchSize.intValue());
        }
        return payload;
    }

    private String buildEtlConfigJson(EtlJobCreateRequest request) {
        if (request.etlConfigJson() != null && !request.etlConfigJson().isBlank()) {
            return request.etlConfigJson();
        }
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("batchSize", request.batchSize() == null ? 200 : request.batchSize());
        config.put("forceReanalyze", Boolean.TRUE.equals(request.forceReanalyze()));
        if (request.movieId() != null) {
            config.put("movieId", request.movieId());
        }
        return toSimpleJson(config);
    }

    private String toSimpleJson(Map<String, Object> config) {
        StringBuilder builder = new StringBuilder("{");
        int index = 0;
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            if (index++ > 0) {
                builder.append(',');
            }
            builder.append('"').append(entry.getKey()).append('"').append(':');
            Object value = entry.getValue();
            if (value instanceof Number || value instanceof Boolean) {
                builder.append(value);
            } else {
                builder.append('"').append(String.valueOf(value).replace("\"", "\\\"")).append('"');
            }
        }
        return builder.append('}').toString();
    }

    private Long extractLong(String json, String fieldName) {
        String marker = "\"" + fieldName + "\":";
        int index = json.indexOf(marker);
        if (index < 0) {
            return null;
        }
        int start = index + marker.length();
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) {
            start++;
        }
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        if (end == start) {
            return null;
        }
        return Long.parseLong(json.substring(start, end));
    }

    private EtlJobEntity requireJob(Long jobId) {
        EtlJobEntity job = etlJobMapper.selectById(jobId);
        if (job == null) {
            throw new BusinessException(ErrorCode.TASK_001);
        }
        return job;
    }

    private String resolveCallbackStatus(EtlJobEntity job, TaskCallbackRequest request) {
        if (request.status() == null || request.status().isBlank()) {
            return job.getStatus();
        }
        return request.status();
    }

    private String resolveLogLevel(TaskCallbackRequest request) {
        if (request.logLevel() == null || request.logLevel().isBlank()) {
            return LOG_LEVEL_INFO;
        }
        return request.logLevel();
    }

    private String resolveLogMessage(TaskCallbackRequest request) {
        if (request.message() != null && !request.message().isBlank()) {
            return request.message();
        }
        return "ETL task callback: " + request.eventType();
    }

    private String resolveLogContext(TaskCallbackRequest request) {
        if (request.resultJson() != null && !request.resultJson().isBlank()) {
            return request.resultJson();
        }
        if (request.metricsJson() != null && !request.metricsJson().isBlank()) {
            return request.metricsJson();
        }
        return null;
    }

    private boolean isTerminalStatus(String status) {
        return STATUS_SUCCESS.equals(status) || STATUS_FAILED.equals(status) || STATUS_STOPPED.equals(status);
    }

    private void insertLog(EtlJobEntity job, Integer stepNo, String logLevel, String message, String contextJson) {
        TaskJobLogEntity log = new TaskJobLogEntity();
        log.setId(idGenerator.nextId());
        log.setTaskType(job.getJobType());
        log.setJobId(job.getId());
        log.setRunId(job.getRunId());
        log.setTraceId(job.getTraceId());
        log.setStepNo(stepNo);
        log.setLogLevel(logLevel);
        log.setMessage(message);
        log.setContextJson(contextJson);
        log.setCreatedAt(LocalDateTime.now());
        taskJobLogMapper.insert(log);
    }

    private void putProgress(EtlJobEntity job, String message) {
        Map<String, Object> progress = new LinkedHashMap<>();
        progress.put("jobId", job.getId());
        progress.put("runId", job.getRunId());
        progress.put("taskType", job.getJobType());
        progress.put("status", job.getStatus());
        progress.put("message", message);
        progress.put("updatedAt", LocalDateTime.now().toString());
        cacheClient.put(RedisKeys.taskProgress(job.getId(), job.getRunId()), progress, CacheTtlConstants.TASK_PROGRESS);
    }

    private void evictSentimentCaches() {
        cacheClient.deleteAll(cacheClient.keys("analytics:sentiment:*"));
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
            return;
        }
        action.run();
    }

    private EtlJobVO toVO(EtlJobEntity entity) {
        return EtlJobVO.builder()
                .jobId(entity.getId())
                .jobName(entity.getJobName())
                .runId(entity.getRunId())
                .jobType(entity.getJobType())
                .status(entity.getStatus())
                .startedAt(entity.getStartedAt())
                .finishedAt(entity.getFinishedAt())
                .build();
    }

    private EtlJobDetailVO toDetailVO(EtlJobEntity entity, List<JobLogVO> logsPreview) {
        return EtlJobDetailVO.builder()
                .jobId(entity.getId())
                .parentJobId(entity.getParentJobId())
                .jobName(entity.getJobName())
                .runId(entity.getRunId())
                .traceId(entity.getTraceId())
                .jobType(entity.getJobType())
                .sourcePath(entity.getSourcePath())
                .targetTable(entity.getTargetTable())
                .etlConfigJson(entity.getEtlConfigJson())
                .status(entity.getStatus())
                .errorCode(entity.getErrorCode())
                .runMode(entity.getRunMode())
                .stepCount(entity.getStepCount())
                .successCount(entity.getSuccessCount())
                .failedCount(entity.getFailedCount())
                .qualityReportJson(entity.getQualityReportJson())
                .startedAt(entity.getStartedAt())
                .finishedAt(entity.getFinishedAt())
                .logsPreview(logsPreview)
                .build();
    }

    private JobLogVO toLogVO(TaskJobLogEntity entity) {
        return JobLogVO.builder()
                .logId(entity.getId())
                .runId(entity.getRunId())
                .traceId(entity.getTraceId())
                .stepNo(entity.getStepNo())
                .logLevel(entity.getLogLevel())
                .message(entity.getMessage())
                .contextJson(entity.getContextJson())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private JobSubmitVO toSubmitVO(EtlJobEntity job, String message) {
        return JobSubmitVO.builder()
                .jobId(job.getId())
                .runId(job.getRunId())
                .status(job.getStatus())
                .traceId(job.getTraceId())
                .acceptedAt(LocalDateTime.now())
                .message(message)
                .build();
    }

    private String normalizeJobType(String jobType) {
        if (jobType == null || jobType.isBlank()) {
            return null;
        }
        return jobType.trim().toUpperCase();
    }

    private String defaultString(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
