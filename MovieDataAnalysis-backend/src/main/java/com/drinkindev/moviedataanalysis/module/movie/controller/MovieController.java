package com.drinkindev.moviedataanalysis.module.movie.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.movie.dto.MoviePageQuery;
import com.drinkindev.moviedataanalysis.module.movie.service.MovieService;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCardVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCreditVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieDetailVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieMediaVO;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/movies")
public class MovieController {

    private final MovieService movieService;

    @GetMapping
    public ApiResponse<PageResponse<MovieCardVO>> pageMovies(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) List<Long> genreIds,
            @RequestParam(required = false) Integer yearStart,
            @RequestParam(required = false) Integer yearEnd,
            @RequestParam(required = false) BigDecimal scoreMin,
            @RequestParam(required = false) BigDecimal scoreMax,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDirection,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(movieService.pageMovies(new MoviePageQuery(
                keyword,
                genreIds,
                yearStart,
                yearEnd,
                scoreMin,
                scoreMax,
                sortBy,
                sortDirection,
                pageNo,
                pageSize)));
    }

    @GetMapping("/{movieId}")
    public ApiResponse<MovieDetailVO> getMovieDetail(@PathVariable Long movieId) {
        return ApiResponse.success(movieService.getMovieDetail(movieId));
    }

    @PostMapping("/{movieId}/views")
    public ApiResponse<Void> recordMovieView(@PathVariable Long movieId) {
        movieService.recordMovieView(movieId);
        return ApiResponse.success();
    }

    @GetMapping("/{movieId}/credits")
    public ApiResponse<List<MovieCreditVO>> getMovieCredits(@PathVariable Long movieId) {
        return ApiResponse.success(movieService.getMovieCredits(movieId));
    }

    @GetMapping("/{movieId}/media")
    public ApiResponse<MovieMediaVO> getMovieMedia(@PathVariable Long movieId) {
        return ApiResponse.success(movieService.getMovieMedia(movieId));
    }
}
