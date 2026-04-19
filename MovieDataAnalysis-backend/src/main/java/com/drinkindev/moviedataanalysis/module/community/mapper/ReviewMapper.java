package com.drinkindev.moviedataanalysis.module.community.mapper;

import com.drinkindev.moviedataanalysis.module.community.entity.ReviewProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ReviewMapper {

    long countApprovedByMovieId(@Param("movieId") Long movieId);

    List<ReviewProjection> selectApprovedByMovieId(
            @Param("movieId") Long movieId,
            @Param("sortType") String sortType,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    List<ReviewProjection> selectHotReviews(
            @Param("movieId") Long movieId,
            @Param("limit") int limit);
}
