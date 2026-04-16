package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.module.admin.entity.DataSourceConfigEntity;
import com.drinkindev.moviedataanalysis.module.admin.mapper.DataSourceConfigMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.DataSourceConfigService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DataSourceConfigServiceImpl implements DataSourceConfigService {

    private static final String TMDB_SOURCE_TYPE = "TMDB";

    private final DataSourceConfigMapper dataSourceConfigMapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<DataSourceConfigEntity> findEnabledTmdbSource() {
        return Optional.ofNullable(dataSourceConfigMapper.selectEnabledBySourceType(TMDB_SOURCE_TYPE));
    }
}
