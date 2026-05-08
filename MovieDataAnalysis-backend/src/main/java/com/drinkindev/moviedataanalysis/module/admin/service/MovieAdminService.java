package com.drinkindev.moviedataanalysis.module.admin.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.admin.dto.MovieAdminUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.vo.MovieAdminDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.MovieAdminVO;

public interface MovieAdminService {

    PageResponse<MovieAdminVO> pageMovies(
            String keyword,
            String status,
            Long pageNo,
            Long pageSize);

    MovieAdminDetailVO getMovie(Long movieId);

    IdVO createMovie(MovieAdminUpsertRequest request);

    void updateMovie(Long movieId, MovieAdminUpsertRequest request);

    void publishMovie(Long movieId);

    void offlineMovie(Long movieId);

    void deleteMovie(Long movieId);
}
