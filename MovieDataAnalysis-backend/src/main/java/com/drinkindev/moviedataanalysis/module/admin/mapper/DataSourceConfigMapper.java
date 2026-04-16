package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.DataSourceConfigEntity;
import org.apache.ibatis.annotations.Param;

public interface DataSourceConfigMapper {

    DataSourceConfigEntity selectById(@Param("id") Long id);

    DataSourceConfigEntity selectEnabledBySourceType(@Param("sourceType") String sourceType);
}
