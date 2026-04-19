package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.movie.service.GenreService;
import com.drinkindev.moviedataanalysis.module.movie.vo.GenreVO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/genres")
public class GenreAdminController {

    private final GenreService genreService;

    @GetMapping
    public ApiResponse<List<GenreVO>> listGenres() {
        return ApiResponse.success(genreService.listEnabledGenres());
    }

    @PostMapping("/refresh-cache")
    public ApiResponse<Void> refreshGenreCache() {
        genreService.refreshGenreCache();
        return ApiResponse.success();
    }
}
