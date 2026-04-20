package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.EtlJobCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.EtlJobRunRequest;
import com.drinkindev.moviedataanalysis.module.admin.vo.EtlJobDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.EtlJobVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.JobSubmitVO;
import com.drinkindev.moviedataanalysis.module.task.dto.TaskCallbackRequest;
import com.drinkindev.moviedataanalysis.module.task.vo.JobLogVO;

public interface EtlJobService {

    PageResponse<EtlJobVO> pageJobs(String status, String jobType, Long pageNo, Long pageSize);

    JobSubmitVO createAndRunJob(EtlJobCreateRequest request);

    EtlJobDetailVO getJobDetail(Long jobId);

    JobSubmitVO runJob(Long jobId, EtlJobRunRequest request);

    JobSubmitVO retryJob(Long jobId);

    void stopJob(Long jobId);

    PageResponse<JobLogVO> pageLogs(Long jobId, String runId, Long pageNo, Long pageSize);

    void handleEtlCallback(Long jobId, TaskCallbackRequest request);
}
