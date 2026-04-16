package com.drinkindev.moviedataanalysis.module.movie.mapper;

import com.drinkindev.moviedataanalysis.module.movie.entity.GenreEntity;
import java.util.List;

public interface GenreMapper {

    List<GenreEntity> selectEnabledGenres();
}
