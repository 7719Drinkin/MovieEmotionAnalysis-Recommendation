package com.drinkindev.moviedataanalysis.module.file.mapper;

import com.drinkindev.moviedataanalysis.module.file.entity.FileResourceEntity;
import org.apache.ibatis.annotations.Param;

public interface FileResourceMapper {

    int insert(FileResourceEntity entity);

    FileResourceEntity selectActiveByStoredFileName(@Param("storedFileName") String storedFileName);
}
