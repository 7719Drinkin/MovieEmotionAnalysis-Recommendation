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
import com.drinkindev.moviedataanalysis.infra.client.pythonetl.PythonEtlClient;
import com.drinkindev.moviedataanalysis.infra.client.pythonetl.SourceSyncRunCommand;
import com.drinkindev.moviedataanalysis.infra.client.pythonetl.SourceSyncStopCommand;
import com.drinkindev.moviedataanalysis.module.admin.dto.SourceSyncJobCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.DataSourceConfigEntity;
import com.drinkindev.moviedataanalysis.module.admin.entity.SourceSyncJobEntity;
import com.drinkindev.moviedataanalysis.module.admin.mapper.DataSourceConfigMapper;
import com.drinkindev.moviedataanalysis.module.admin.mapper.SourceSyncJobMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.SourceSyncJobService;
import com.drinkindev.moviedataanalysis.module.admin.vo.JobSubmitVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.SourceSyncJobDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.SourceSyncJobVO;
import com.drinkindev.moviedataanalysis.module.task.entity.TaskJobLogEntity;
import com.drinkindev.moviedataanalysis.module.task.mapper.TaskJobLogMapper;
import com.drinkindev.moviedataanalysis.module.task.dto.TaskCallbackRequest;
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
public class SourceSyncJobServiceImpl implements SourceSyncJobService {

    private static final String STATUS_ENABLED = "ENABLED";
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_RUNNING = "RUNNING";
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_STOPPED = "STOPPED";
    private static final String TASK_TYPE_SOURCE_SYNC = "SOURCE_SYNC";
    private static final String TRIGGER_TYPE_MANUAL = "MANUAL";
    private static final String TRIGGER_TYPE_RETRY = "RETRY";
    private static final String EVENT_TYPE_ACCEPTED = "ACCEPTED";
    private static final String EVENT_TYPE_PROGRESS = "PROGRESS";
    private static final String EVENT_TYPE_LOG = "LOG";
    private static final String EVENT_TYPE_RESULT = "RESULT";
    private static final String LOG_LEVEL_INFO = "INFO";
    private static final String LOG_LEVEL_ERROR = "ERROR";
    private static final int DEFAULT_BATCH_SIZE = 100;
    private static final int DEFAULT_PRIORITY = 5;
    private static final int LOG_PREVIEW_SIZE = 10;

    private final DataSourceConfigMapper dataSourceConfigMapper;
    private final SourceSyncJobMapper sourceSyncJobMapper;
    private final TaskJobLogMapper taskJobLogMapper;
    private final IdGenerator idGenerator;
    private final RunIdGenerator runIdGenerator;
    private final CacheClient cacheClient;
    private final DistributedLockService distributedLockService;
    private final PythonEtlClient pythonEtlClient;
    private final PythonEtlProperties pythonEtlProperties;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SourceSyncJobVO> pageJobs(String status, Long sourceId, Long pageNo, Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        long total = sourceSyncJobMapper.countPage(status, sourceId);
        List<SourceSyncJobVO> records = sourceSyncJobMapper
                .selectPage(status, sourceId, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public JobSubmitVO createJob(SourceSyncJobCreateRequest request) {
        DataSourceConfigEntity source = requireEnabledSource(request.sourceId());
        return createJobWithLock(source, () -> {
            assertNoActiveSourceJob(source.getId());
            SourceSyncJobEntity job = buildJob(request, source, TRIGGER_TYPE_MANUAL);
            sourceSyncJobMapper.insert(job);
            insertLog(job, 1, LOG_LEVEL_INFO, "数据同步任务已创建，准备下发 Python ETL", null);
            putProgress(job, "数据同步任务已受理");
            dispatchRunAfterCommit(job, source);
            return toSubmitVO(job, "数据同步任务已创建，事务提交后下发 Python ETL");
        });
    }

    @Override
    @Transactional(readOnly = true)
    public SourceSyncJobDetailVO getJobDetail(Long jobId) {
        SourceSyncJobEntity job = requireJob(jobId);
        List<JobLogVO> logsPreview = taskJobLogMapper
                .selectByJobRun(jobId, job.getRunId(), 0, LOG_PREVIEW_SIZE)
                .stream()
                .map(this::toLogVO)
                .toList();
        return toDetailVO(job, logsPreview);
    }

    @Override
    @Transactional
    public void stopJob(Long jobId) {
        SourceSyncJobEntity job = requireJob(jobId);
        if (!STATUS_PENDING.equals(job.getStatus()) && !STATUS_RUNNING.equals(job.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_002);
        }

        LocalDateTime finishedAt = LocalDateTime.now();
        sourceSyncJobMapper.updateStatus(jobId, STATUS_STOPPED, job.getProgress(), null, "管理员手动停止任务", finishedAt);
        job.setStatus(STATUS_STOPPED);
        job.setFinishedAt(finishedAt);
        insertLog(job, 99, LOG_LEVEL_INFO, "管理员手动停止数据同步任务", null);
        putProgress(job, "任务已停止");
        dispatchStopAfterCommit(job);
    }

    @Override
    @Transactional
    public JobSubmitVO retryJob(Long jobId) {
        SourceSyncJobEntity oldJob = requireJob(jobId);
        if (STATUS_PENDING.equals(oldJob.getStatus()) || STATUS_RUNNING.equals(oldJob.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_002);
        }

        DataSourceConfigEntity source = requireEnabledSource(oldJob.getSourceId());
        return createJobWithLock(source, () -> {
            assertNoActiveSourceJob(source.getId());
            SourceSyncJobCreateRequest request = new SourceSyncJobCreateRequest(
                    source.getId(),
                    oldJob.getJobName(),
                    oldJob.getSyncMode(),
                    oldJob.getBatchSize(),
                    oldJob.getPriority(),
                    oldJob.getTaskRemark());
            SourceSyncJobEntity retryJob = buildJob(request, source, TRIGGER_TYPE_RETRY);
            retryJob.setTaskRemark(appendRetryRemark(oldJob, retryJob.getTaskRemark()));
            sourceSyncJobMapper.insert(retryJob);
            insertLog(retryJob, 1, LOG_LEVEL_INFO, "数据同步重试任务已创建，准备下发 Python ETL",
                    "{\"retryFromRunId\":\"" + oldJob.getRunId() + "\"}");
            putProgress(retryJob, "数据同步重试任务已受理");
            dispatchRunAfterCommit(retryJob, source);
            return toSubmitVO(retryJob, "重试任务已创建，事务提交后下发 Python ETL");
        });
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
    public void handleSourceSyncCallback(Long jobId, TaskCallbackRequest request) {
        SourceSyncJobEntity job = requireJob(jobId);
        if (request.runId() == null || !request.runId().equals(job.getRunId())) {
            throw new BusinessException(ErrorCode.TASK_004);
        }
        if (EVENT_TYPE_RESULT.equals(request.eventType()) && isTerminalStatus(job.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_006);
        }

        LocalDateTime now = LocalDateTime.now();
        String nextStatus = resolveCallbackStatus(job, request);
        Integer nextProgress = resolveCallbackProgress(job, request, nextStatus);
        LocalDateTime startedAt = EVENT_TYPE_ACCEPTED.equals(request.eventType()) ? now : null;
        LocalDateTime finishedAt = EVENT_TYPE_RESULT.equals(request.eventType())
                ? request.finishedAt() == null ? now : request.finishedAt()
                : null;

        sourceSyncJobMapper.updateFromCallback(
                jobId,
                nextStatus,
                nextProgress,
                request.successCount(),
                request.failedCount(),
                request.errorCode(),
                isFailureStatus(nextStatus) ? request.message() : null,
                startedAt,
                finishedAt);

        job.setStatus(nextStatus == null ? job.getStatus() : nextStatus);
        job.setProgress(nextProgress == null ? job.getProgress() : nextProgress);
        job.setSuccessCount(request.successCount() == null ? job.getSuccessCount() : request.successCount());
        job.setFailedCount(request.failedCount() == null ? job.getFailedCount() : request.failedCount());
        job.setErrorCode(request.errorCode());
        job.setErrorMessage(isFailureStatus(nextStatus) ? request.message() : job.getErrorMessage());
        job.setStartedAt(startedAt == null ? job.getStartedAt() : startedAt);
        job.setFinishedAt(finishedAt);

        if (shouldInsertCallbackLog(request)) {
            insertLog(job, request.stepNo(), resolveLogLevel(request), resolveLogMessage(request), resolveLogContext(request));
        }
        putProgress(job, resolveLogMessage(request));
    }

    private SourceSyncJobEntity buildJob(SourceSyncJobCreateRequest request, DataSourceConfigEntity source,
            String triggerType) {
        LocalDateTime now = LocalDateTime.now();
        long jobId = idGenerator.nextId();
        SourceSyncJobEntity job = new SourceSyncJobEntity();
        job.setId(jobId);
        job.setSourceId(source.getId());
        job.setSourceName(source.getSourceName());
        job.setJobName(request.jobName());
        job.setRunId(runIdGenerator.sourceSyncRunId(jobId));
        job.setTraceId(TraceIdContext.getTraceId());
        job.setSyncMode(request.syncMode());
        job.setBatchSize(request.batchSize() == null ? DEFAULT_BATCH_SIZE : request.batchSize());
        job.setPriority(request.priority() == null ? DEFAULT_PRIORITY : request.priority());
        job.setTaskRemark(request.taskRemark());
        job.setStatus(STATUS_PENDING);
        job.setProgress(0);
        job.setSuccessCount(0);
        job.setFailedCount(0);
        job.setTriggerType(triggerType);
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return job;
    }

    private DataSourceConfigEntity requireEnabledSource(Long sourceId) {
        DataSourceConfigEntity source = dataSourceConfigMapper.selectById(sourceId);
        if (source == null) {
            throw new BusinessException(ErrorCode.SOURCE_001);
        }
        if (!STATUS_ENABLED.equals(source.getStatus())) {
            throw new BusinessException(ErrorCode.SOURCE_002);
        }
        return source;
    }

    private SourceSyncJobEntity requireJob(Long jobId) {
        SourceSyncJobEntity job = sourceSyncJobMapper.selectById(jobId);
        if (job == null) {
            throw new BusinessException(ErrorCode.TASK_001);
        }
        return job;
    }

    private void assertNoActiveSourceJob(Long sourceId) {
        if (sourceSyncJobMapper.countActiveBySourceId(sourceId) > 0) {
            throw new BusinessException(ErrorCode.TASK_003);
        }
    }

    private void dispatchRunAfterCommit(SourceSyncJobEntity job, DataSourceConfigEntity source) {
        runAfterCommit(() -> {
            try {
                pythonEtlClient.runSourceSyncJob(new SourceSyncRunCommand(
                        job.getId(),
                        job.getRunId(),
                        job.getTraceId(),
                        pythonEtlProperties.getCallbackPathPrefix() + "/source-sync-jobs/" + job.getId(),
                        buildSourceSyncPayload(job, source)));
                insertLog(job, 2, LOG_LEVEL_INFO, "数据同步任务已下发 Python ETL", null);
            } catch (BusinessException exception) {
                markDispatchFailed(job);
            }
        });
    }

    private void dispatchStopAfterCommit(SourceSyncJobEntity job) {
        runAfterCommit(() -> {
            try {
                pythonEtlClient.stopSourceSyncJob(new SourceSyncStopCommand(job.getId(), job.getRunId(), job.getTraceId()));
                insertLog(job, 100, LOG_LEVEL_INFO, "停止指令已下发 Python ETL", null);
            } catch (BusinessException exception) {
                insertLog(job, 100, LOG_LEVEL_ERROR, "停止指令下发 Python ETL 失败: " + exception.getMessage(), null);
            }
        });
    }

    private Map<String, Object> buildSourceSyncPayload(SourceSyncJobEntity job, DataSourceConfigEntity source) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sourceId", source.getId());
        payload.put("sourceName", source.getSourceName());
        payload.put("sourceType", source.getSourceType());
        payload.put("baseUrl", source.getBaseUrl());
        payload.put("defaultLanguage", source.getDefaultLanguage());
        payload.put("defaultRegion", source.getDefaultRegion());
        payload.put("syncConfigJson", source.getSyncConfigJson() == null ? "" : source.getSyncConfigJson());
        payload.put("syncMode", job.getSyncMode());
        payload.put("jobName", job.getJobName());
        payload.put("batchSize", job.getBatchSize());
        payload.put("priority", job.getPriority());
        return payload;
    }

    private void markDispatchFailed(SourceSyncJobEntity job) {
        LocalDateTime finishedAt = LocalDateTime.now();
        job.setStatus(STATUS_FAILED);
        job.setErrorCode(ErrorCode.INTEGRATION_002.getCode());
        job.setErrorMessage(ErrorCode.INTEGRATION_002.getMessage());
        job.setFinishedAt(finishedAt);
        sourceSyncJobMapper.updateStatus(
                job.getId(),
                STATUS_FAILED,
                job.getProgress(),
                ErrorCode.INTEGRATION_002.getCode(),
                ErrorCode.INTEGRATION_002.getMessage(),
                finishedAt);
        insertLog(job, 2, LOG_LEVEL_ERROR, "Python ETL 服务不可用，任务下发失败", null);
        putProgress(job, "Python ETL 服务不可用，任务下发失败");
    }

    private JobSubmitVO createJobWithLock(DataSourceConfigEntity source, JobCreationAction action) {
        String lockKey = RedisKeys.taskLock(TASK_TYPE_SOURCE_SYNC, String.valueOf(source.getId()));
        String lockValue = TraceIdContext.getTraceId();
        if (!distributedLockService.tryLock(lockKey, lockValue, CacheTtlConstants.TASK_LOCK)) {
            throw new BusinessException(ErrorCode.TASK_003);
        }

        try {
            return action.create();
        } finally {
            unlockAfterTransactionCompletion(lockKey, lockValue);
        }
    }

    private void unlockAfterTransactionCompletion(String lockKey, String lockValue) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            distributedLockService.unlock(lockKey, lockValue);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                distributedLockService.unlock(lockKey, lockValue);
            }
        });
    }

    private void runAfterCommit(Runnable runnable) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            runnable.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                runnable.run();
            }
        });
    }

    private void insertLog(SourceSyncJobEntity job, Integer stepNo, String logLevel, String message, String contextJson) {
        TaskJobLogEntity log = new TaskJobLogEntity();
        log.setId(idGenerator.nextId());
        log.setTaskType(TASK_TYPE_SOURCE_SYNC);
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

    private void putProgress(SourceSyncJobEntity job, String message) {
        cacheClient.put(RedisKeys.taskProgress(job.getId(), job.getRunId()), Map.of(
                "jobId", job.getId(),
                "runId", job.getRunId(),
                "status", job.getStatus(),
                "progress", job.getProgress(),
                "message", message,
                "updatedAt", LocalDateTime.now().toString()), CacheTtlConstants.TASK_PROGRESS);
    }

    private String appendRetryRemark(SourceSyncJobEntity oldJob, String remark) {
        String retryRemark = "retryFromRunId=" + oldJob.getRunId();
        if (remark == null || remark.isBlank()) {
            return retryRemark;
        }
        return remark + "; " + retryRemark;
    }

    private boolean isTerminalStatus(String status) {
        return STATUS_SUCCESS.equals(status) || STATUS_FAILED.equals(status) || STATUS_STOPPED.equals(status);
    }

    private boolean isFailureStatus(String status) {
        return STATUS_FAILED.equals(status);
    }

    private String resolveCallbackStatus(SourceSyncJobEntity job, TaskCallbackRequest request) {
        if (EVENT_TYPE_ACCEPTED.equals(request.eventType())) {
            return STATUS_RUNNING;
        }
        if (request.status() == null || request.status().isBlank()) {
            return EVENT_TYPE_LOG.equals(request.eventType()) ? null : job.getStatus();
        }
        return request.status();
    }

    private Integer resolveCallbackProgress(SourceSyncJobEntity job, TaskCallbackRequest request, String nextStatus) {
        if (request.progress() != null) {
            return Math.max(0, Math.min(100, request.progress()));
        }
        if (STATUS_SUCCESS.equals(nextStatus)) {
            return 100;
        }
        return job.getProgress();
    }

    private boolean shouldInsertCallbackLog(TaskCallbackRequest request) {
        return EVENT_TYPE_LOG.equals(request.eventType())
                || EVENT_TYPE_RESULT.equals(request.eventType())
                || request.message() != null && !request.message().isBlank();
    }

    private String resolveLogLevel(TaskCallbackRequest request) {
        if (request.logLevel() != null && !request.logLevel().isBlank()) {
            return request.logLevel();
        }
        if (STATUS_FAILED.equals(request.status())) {
            return LOG_LEVEL_ERROR;
        }
        return LOG_LEVEL_INFO;
    }

    private String resolveLogMessage(TaskCallbackRequest request) {
        if (request.message() != null && !request.message().isBlank()) {
            return request.message();
        }
        if (request.stepName() != null && !request.stepName().isBlank()) {
            return request.stepName();
        }
        return "任务回调事件: " + request.eventType();
    }

    private String resolveLogContext(TaskCallbackRequest request) {
        if (request.resultJson() != null && !request.resultJson().isBlank()) {
            return request.resultJson();
        }
        if (request.qualityReportJson() != null && !request.qualityReportJson().isBlank()) {
            return request.qualityReportJson();
        }
        if (request.metricsJson() != null && !request.metricsJson().isBlank()) {
            return request.metricsJson();
        }
        return request.resourceUsageJson();
    }

    private JobSubmitVO toSubmitVO(SourceSyncJobEntity job, String message) {
        return JobSubmitVO.builder()
                .jobId(job.getId())
                .runId(job.getRunId())
                .status(job.getStatus())
                .traceId(job.getTraceId())
                .acceptedAt(LocalDateTime.now())
                .message(message)
                .build();
    }

    private SourceSyncJobVO toVO(SourceSyncJobEntity job) {
        return SourceSyncJobVO.builder()
                .jobId(job.getId())
                .jobName(job.getJobName())
                .runId(job.getRunId())
                .sourceName(job.getSourceName())
                .status(job.getStatus())
                .progress(job.getProgress())
                .startedAt(job.getStartedAt())
                .finishedAt(job.getFinishedAt())
                .build();
    }

    private SourceSyncJobDetailVO toDetailVO(SourceSyncJobEntity job, List<JobLogVO> logsPreview) {
        return SourceSyncJobDetailVO.builder()
                .jobId(job.getId())
                .jobName(job.getJobName())
                .runId(job.getRunId())
                .sourceName(job.getSourceName())
                .status(job.getStatus())
                .progress(job.getProgress())
                .startedAt(job.getStartedAt())
                .finishedAt(job.getFinishedAt())
                .traceId(job.getTraceId())
                .syncMode(job.getSyncMode())
                .batchSize(job.getBatchSize())
                .priority(job.getPriority())
                .taskRemark(job.getTaskRemark())
                .successCount(job.getSuccessCount())
                .failedCount(job.getFailedCount())
                .errorCode(job.getErrorCode())
                .errorMessage(job.getErrorMessage())
                .createdBy(job.getCreatedBy())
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

    @FunctionalInterface
    private interface JobCreationAction {
        JobSubmitVO create();
    }
}
