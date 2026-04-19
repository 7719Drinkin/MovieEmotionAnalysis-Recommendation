package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.RunIdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.DistributedLockService;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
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
import com.drinkindev.moviedataanalysis.module.task.vo.JobLogVO;
import java.time.LocalDateTime;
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
    private static final String STATUS_STOPPED = "STOPPED";
    private static final String TASK_TYPE_SOURCE_SYNC = "SOURCE_SYNC";
    private static final String TRIGGER_TYPE_MANUAL = "MANUAL";
    private static final String TRIGGER_TYPE_RETRY = "RETRY";
    private static final String LOG_LEVEL_INFO = "INFO";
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
            insertLog(job, 1, LOG_LEVEL_INFO, "数据同步任务已创建，等待 Python ETL 接入", null);
            putProgress(job, "数据同步任务已受理");
            return toSubmitVO(job, "数据同步任务已创建，当前处于待执行状态");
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
            insertLog(retryJob, 1, LOG_LEVEL_INFO, "数据同步重试任务已创建，等待 Python ETL 接入",
                    "{\"retryFromRunId\":\"" + oldJob.getRunId() + "\"}");
            putProgress(retryJob, "数据同步重试任务已受理");
            return toSubmitVO(retryJob, "重试任务已创建，当前处于待执行状态");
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
