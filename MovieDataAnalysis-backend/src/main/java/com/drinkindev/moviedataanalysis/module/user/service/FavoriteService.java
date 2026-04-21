package com.drinkindev.moviedataanalysis.module.user.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.user.dto.FavoriteCreateRequest;
import com.drinkindev.moviedataanalysis.module.user.dto.FavoriteDeleteRequest;
import com.drinkindev.moviedataanalysis.module.user.vo.FavoriteItemVO;

public interface FavoriteService {

    PageResponse<FavoriteItemVO> pageMyFavorites(String targetType, Long pageNo, Long pageSize);

    void addFavorite(FavoriteCreateRequest request);

    void deleteFavorite(FavoriteDeleteRequest request);
}
