package com.drinkindev.moviedataanalysis.module.movie.mapper;

import com.drinkindev.moviedataanalysis.module.movie.entity.MovieEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface MovieMapper {

    MovieEntity selectById(@Param("id") Long id);

    List<MovieEntity> selectByIds(@Param("ids") List<Long> ids);
}
