package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.DataSourceConfigEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface DataSourceConfigMapper {

    DataSourceConfigEntity selectById(@Param("id") Long id);

    DataSourceConfigEntity selectEnabledBySourceType(@Param("sourceType") String sourceType);

    long countPage(@Param("keyword") String keyword, @Param("status") String status);

    List<DataSourceConfigEntity> selectPage(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    int insert(DataSourceConfigEntity entity);

    int update(DataSourceConfigEntity entity);

    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
