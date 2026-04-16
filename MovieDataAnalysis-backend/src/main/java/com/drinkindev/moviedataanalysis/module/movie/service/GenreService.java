package com.drinkindev.moviedataanalysis.module.movie.service;

import com.drinkindev.moviedataanalysis.module.movie.entity.GenreEntity;
import java.util.List;

public interface GenreService {

    List<GenreEntity> listEnabledGenres();

    void refreshGenreCache();
}
