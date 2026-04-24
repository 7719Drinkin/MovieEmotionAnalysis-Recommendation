package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.admin.dto.GenreUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.GenreAdminService;
import com.drinkindev.moviedataanalysis.module.movie.vo.GenreVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/genres")
public class GenreAdminController {

    private final GenreAdminService genreAdminService;

    @GetMapping
    public ApiResponse<List<GenreVO>> listGenres() {
        return ApiResponse.success(genreAdminService.listGenres());
    }

    @PostMapping
    public ApiResponse<IdVO> createGenre(@Valid @RequestBody GenreUpsertRequest request) {
        return ApiResponse.success(genreAdminService.createGenre(request));
    }

    @PutMapping("/{genreId}")
    public ApiResponse<Void> updateGenre(
            @PathVariable Long genreId,
            @Valid @RequestBody GenreUpsertRequest request) {
        genreAdminService.updateGenre(genreId, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{genreId}")
    public ApiResponse<Void> deleteGenre(@PathVariable Long genreId) {
        genreAdminService.deleteGenre(genreId);
        return ApiResponse.success();
    }

    @PostMapping("/refresh-cache")
    public ApiResponse<Void> refreshGenreCache() {
        genreAdminService.refreshGenreCache();
        return ApiResponse.success();
    }
}
