package com.drinkindev.moviedataanalysis.module.movie.service;

import com.drinkindev.moviedataanalysis.module.movie.vo.GenreVO;
import java.util.List;

public interface GenreService {

    List<GenreVO> listEnabledGenres();

    void refreshGenreCache();
}
