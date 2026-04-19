package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.module.admin.dto.DataSourceCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.DataSourceUpdateRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.DataSourceConfigEntity;
import com.drinkindev.moviedataanalysis.module.admin.mapper.DataSourceConfigMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.DataSourceConfigService;
import com.drinkindev.moviedataanalysis.module.admin.vo.DataSourceVO;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DataSourceConfigServiceImpl implements DataSourceConfigService {

    private static final String TMDB_SOURCE_TYPE = "TMDB";
    private static final String DEFAULT_REGION = "CN";
    private static final String STATUS_ENABLED = "ENABLED";
    private static final String STATUS_DISABLED = "DISABLED";

    private final DataSourceConfigMapper dataSourceConfigMapper;
    private final IdGenerator idGenerator;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DataSourceVO> pageDataSources(String keyword, String status, Long pageNo, Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        long total = dataSourceConfigMapper.countPage(keyword, status);
        List<DataSourceVO> records = dataSourceConfigMapper
                .selectPage(keyword, status, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional
    public Long createDataSource(DataSourceCreateRequest request) {
        LocalDateTime now = LocalDateTime.now();
        DataSourceConfigEntity entity = new DataSourceConfigEntity();
        entity.setId(idGenerator.nextId());
        entity.setSourceName(request.sourceName());
        entity.setSourceType(request.sourceType());
        entity.setBaseUrl(request.baseUrl());
        entity.setAuthMode(request.authMode());
        entity.setDefaultLanguage(request.defaultLanguage());
        entity.setDefaultRegion(normalizeDefaultRegion(request.defaultRegion()));
        entity.setSyncConfigJson(request.syncConfigJson());
        entity.setStatus(STATUS_ENABLED);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        dataSourceConfigMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional
    public void updateDataSource(Long sourceId, DataSourceUpdateRequest request) {
        requireDataSource(sourceId);

        DataSourceConfigEntity entity = new DataSourceConfigEntity();
        entity.setId(sourceId);
        entity.setSourceName(request.sourceName());
        entity.setSourceType(request.sourceType());
        entity.setBaseUrl(request.baseUrl());
        entity.setAuthMode(request.authMode());
        entity.setDefaultLanguage(request.defaultLanguage());
        entity.setDefaultRegion(normalizeDefaultRegion(request.defaultRegion()));
        entity.setSyncConfigJson(request.syncConfigJson());
        entity.setUpdatedAt(LocalDateTime.now());
        dataSourceConfigMapper.update(entity);
    }

    @Override
    @Transactional
    public void enableDataSource(Long sourceId) {
        requireDataSource(sourceId);
        dataSourceConfigMapper.updateStatus(sourceId, STATUS_ENABLED);
    }

    @Override
    @Transactional
    public void disableDataSource(Long sourceId) {
        requireDataSource(sourceId);
        dataSourceConfigMapper.updateStatus(sourceId, STATUS_DISABLED);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DataSourceConfigEntity> findEnabledTmdbSource() {
        return Optional.ofNullable(dataSourceConfigMapper.selectEnabledBySourceType(TMDB_SOURCE_TYPE));
    }

    private DataSourceConfigEntity requireDataSource(Long sourceId) {
        DataSourceConfigEntity entity = dataSourceConfigMapper.selectById(sourceId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.SOURCE_001);
        }
        return entity;
    }

    private DataSourceVO toVO(DataSourceConfigEntity entity) {
        return DataSourceVO.builder()
                .sourceId(entity.getId())
                .sourceName(entity.getSourceName())
                .sourceType(entity.getSourceType())
                .baseUrl(entity.getBaseUrl())
                .defaultLanguage(entity.getDefaultLanguage())
                .defaultRegion(entity.getDefaultRegion())
                .status(entity.getStatus())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private String normalizeDefaultRegion(String defaultRegion) {
        return defaultRegion == null || defaultRegion.isBlank() ? DEFAULT_REGION : defaultRegion;
    }
}
