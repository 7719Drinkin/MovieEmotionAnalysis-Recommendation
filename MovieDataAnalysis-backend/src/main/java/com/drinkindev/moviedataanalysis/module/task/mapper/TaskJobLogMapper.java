package com.drinkindev.moviedataanalysis.module.task.mapper;

import com.drinkindev.moviedataanalysis.module.task.entity.TaskJobLogEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TaskJobLogMapper {

    long countByJobRun(@Param("jobId") Long jobId, @Param("runId") String runId);

    List<TaskJobLogEntity> selectByJobRun(
            @Param("jobId") Long jobId,
            @Param("runId") String runId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    int insert(TaskJobLogEntity entity);
}
