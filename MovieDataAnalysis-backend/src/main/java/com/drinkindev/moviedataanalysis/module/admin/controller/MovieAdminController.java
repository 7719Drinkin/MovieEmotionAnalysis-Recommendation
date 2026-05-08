package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.admin.dto.MovieAdminUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.MovieAdminService;
import com.drinkindev.moviedataanalysis.module.admin.vo.MovieAdminDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.MovieAdminVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/movies")
public class MovieAdminController {

    private final MovieAdminService movieAdminService;

    @GetMapping
    public ApiResponse<PageResponse<MovieAdminVO>> pageMovies(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(movieAdminService.pageMovies(keyword, status, pageNo, pageSize));
    }

    @GetMapping("/{movieId}")
    public ApiResponse<MovieAdminDetailVO> getMovie(@PathVariable Long movieId) {
        return ApiResponse.success(movieAdminService.getMovie(movieId));
    }

    @PostMapping
    public ApiResponse<IdVO> createMovie(@Valid @RequestBody MovieAdminUpsertRequest request) {
        return ApiResponse.success(movieAdminService.createMovie(request));
    }

    @PutMapping("/{movieId}")
    public ApiResponse<Void> updateMovie(
            @PathVariable Long movieId,
            @Valid @RequestBody MovieAdminUpsertRequest request) {
        movieAdminService.updateMovie(movieId, request);
        return ApiResponse.success();
    }

    @PostMapping("/{movieId}/publish")
    public ApiResponse<Void> publishMovie(@PathVariable Long movieId) {
        movieAdminService.publishMovie(movieId);
        return ApiResponse.success();
    }

    @PostMapping("/{movieId}/offline")
    public ApiResponse<Void> offlineMovie(@PathVariable Long movieId) {
        movieAdminService.offlineMovie(movieId);
        return ApiResponse.success();
    }

    @DeleteMapping("/{movieId}")
    public ApiResponse<Void> deleteMovie(@PathVariable Long movieId) {
        movieAdminService.deleteMovie(movieId);
        return ApiResponse.success();
    }
}
