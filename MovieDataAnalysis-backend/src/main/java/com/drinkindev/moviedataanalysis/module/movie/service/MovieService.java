package com.drinkindev.moviedataanalysis.module.movie.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.movie.dto.MoviePageQuery;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCardVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieDetailVO;

public interface MovieService {

    PageResponse<MovieCardVO> pageMovies(MoviePageQuery query);

    MovieDetailVO getMovieDetail(Long movieId);
}
