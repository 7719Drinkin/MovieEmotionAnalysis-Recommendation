package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.SourceSyncJobCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.vo.JobSubmitVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.SourceSyncJobDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.SourceSyncJobVO;
import com.drinkindev.moviedataanalysis.module.task.dto.TaskCallbackRequest;
import com.drinkindev.moviedataanalysis.module.task.vo.JobLogVO;

public interface SourceSyncJobService {

    PageResponse<SourceSyncJobVO> pageJobs(String status, Long sourceId, Long pageNo, Long pageSize);

    JobSubmitVO createJob(SourceSyncJobCreateRequest request);

    SourceSyncJobDetailVO getJobDetail(Long jobId);

    void stopJob(Long jobId);

    JobSubmitVO retryJob(Long jobId);

    PageResponse<JobLogVO> pageLogs(Long jobId, String runId, Long pageNo, Long pageSize);

    void handleSourceSyncCallback(Long jobId, TaskCallbackRequest request);
}
