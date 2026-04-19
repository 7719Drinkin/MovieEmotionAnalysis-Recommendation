package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.admin.dto.DataSourceCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.DataSourceUpdateRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.DataSourceConfigEntity;
import com.drinkindev.moviedataanalysis.module.admin.vo.DataSourceVO;
import java.util.Optional;

public interface DataSourceConfigService {

    PageResponse<DataSourceVO> pageDataSources(String keyword, String status, Long pageNo, Long pageSize);

    Long createDataSource(DataSourceCreateRequest request);

    void updateDataSource(Long sourceId, DataSourceUpdateRequest request);

    void enableDataSource(Long sourceId);

    void disableDataSource(Long sourceId);

    Optional<DataSourceConfigEntity> findEnabledTmdbSource();
}
