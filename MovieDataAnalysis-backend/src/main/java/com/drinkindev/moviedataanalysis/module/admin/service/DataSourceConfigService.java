package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.module.admin.entity.DataSourceConfigEntity;
import java.util.Optional;

public interface DataSourceConfigService {

    Optional<DataSourceConfigEntity> findEnabledTmdbSource();
}
