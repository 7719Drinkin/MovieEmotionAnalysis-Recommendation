package com.drinkindev.moviedataanalysis.module.user.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.user.dto.FavoriteCreateRequest;
import com.drinkindev.moviedataanalysis.module.user.dto.FavoriteDeleteRequest;
import com.drinkindev.moviedataanalysis.module.user.service.FavoriteService;
import com.drinkindev.moviedataanalysis.module.user.vo.FavoriteItemVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users/me/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    @GetMapping
    public ApiResponse<PageResponse<FavoriteItemVO>> pageMyFavorites(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(favoriteService.pageMyFavorites(targetType, pageNo, pageSize));
    }

    @PostMapping
    public ApiResponse<Void> addFavorite(@Valid @RequestBody FavoriteCreateRequest request) {
        favoriteService.addFavorite(request);
        return ApiResponse.success();
    }

    @DeleteMapping
    public ApiResponse<Void> deleteFavorite(@Valid @RequestBody FavoriteDeleteRequest request) {
        favoriteService.deleteFavorite(request);
        return ApiResponse.success();
    }
}
