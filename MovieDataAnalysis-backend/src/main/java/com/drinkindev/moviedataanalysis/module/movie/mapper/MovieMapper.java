package com.drinkindev.moviedataanalysis.module.movie.mapper;

import com.drinkindev.moviedataanalysis.module.movie.entity.MovieEntity;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieCardProjection;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieCreditProjection;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieDetailProjection;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface MovieMapper {

    MovieEntity selectById(@Param("id") Long id);

    List<MovieEntity> selectByIds(@Param("ids") List<Long> ids);

    long countPage(
            @Param("keyword") String keyword,
            @Param("genreIds") List<Long> genreIds,
            @Param("yearStart") Integer yearStart,
            @Param("yearEnd") Integer yearEnd,
            @Param("scoreMin") BigDecimal scoreMin,
            @Param("scoreMax") BigDecimal scoreMax);

    List<MovieCardProjection> selectPage(
            @Param("keyword") String keyword,
            @Param("genreIds") List<Long> genreIds,
            @Param("yearStart") Integer yearStart,
            @Param("yearEnd") Integer yearEnd,
            @Param("scoreMin") BigDecimal scoreMin,
            @Param("scoreMax") BigDecimal scoreMax,
            @Param("sortBy") String sortBy,
            @Param("sortDirection") String sortDirection,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    MovieDetailProjection selectDetailById(@Param("id") Long id);

    long countUserFavorite(
            @Param("userId") Long userId,
            @Param("movieId") Long movieId);

    long countUserActiveRating(
            @Param("userId") Long userId,
            @Param("movieId") Long movieId);

    List<MovieCreditProjection> selectCreditsByMovieId(@Param("movieId") Long movieId);

    List<String> selectGalleryUrlsByMovieId(@Param("movieId") Long movieId);

    int insertBehaviorLog(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("behaviorType") String behaviorType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("traceId") String traceId,
            @Param("extraJson") String extraJson);
}
