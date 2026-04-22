package com.drinkindev.moviedataanalysis.module.movie.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.movie.dto.MoviePageQuery;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCardVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCreditVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieDetailVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieMediaVO;
import java.util.List;

public interface MovieService {

    PageResponse<MovieCardVO> pageMovies(MoviePageQuery query);

    MovieDetailVO getMovieDetail(Long movieId);

    void recordMovieView(Long movieId);

    List<MovieCreditVO> getMovieCredits(Long movieId);

    MovieMediaVO getMovieMedia(Long movieId);
}
