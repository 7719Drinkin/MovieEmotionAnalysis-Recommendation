package com.drinkindev.moviedataanalysis.module.user.mapper;

import com.drinkindev.moviedataanalysis.module.user.entity.FavoriteItemProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface FavoriteMapper {

    long countOnlineMovie(@Param("movieId") Long movieId);

    long countFavorites(
            @Param("userId") Long userId,
            @Param("targetType") String targetType);

    List<FavoriteItemProjection> selectFavorites(
            @Param("userId") Long userId,
            @Param("targetType") String targetType,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    long countUserFavorite(
            @Param("userId") Long userId,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId);

    int insertFavorite(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId);

    int deleteFavorite(
            @Param("userId") Long userId,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId);

    List<Long> selectTopMovieGenreIds(
            @Param("userId") Long userId,
            @Param("limit") int limit);

    int updateFavoriteGenres(
            @Param("userId") Long userId,
            @Param("favoriteGenresJson") String favoriteGenresJson);

    int insertBehaviorLog(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("behaviorType") String behaviorType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("traceId") String traceId,
            @Param("extraJson") String extraJson);
}
