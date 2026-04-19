package com.drinkindev.moviedataanalysis.module.movie.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.movie.service.GenreService;
import com.drinkindev.moviedataanalysis.module.movie.vo.GenreVO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class GenreController {

    private final GenreService genreService;

    @GetMapping("/genres")
    public ApiResponse<List<GenreVO>> listGenres() {
        return ApiResponse.success(genreService.listEnabledGenres());
    }
}
