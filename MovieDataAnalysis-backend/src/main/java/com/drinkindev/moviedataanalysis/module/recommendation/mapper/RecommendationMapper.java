package com.drinkindev.moviedataanalysis.module.recommendation.mapper;

import com.drinkindev.moviedataanalysis.module.recommendation.entity.RecommendationCandidateProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface RecommendationMapper {

    long countOnlineMovie(@Param("movieId") Long movieId);

    List<Long> selectActiveNegativeFeedbackMovieIds(@Param("userId") Long userId);

    List<RecommendationCandidateProjection> selectHotCandidates(
            @Param("scene") String scene,
            @Param("limit") int limit);

    List<RecommendationCandidateProjection> selectPersonalizedCandidates(
            @Param("userId") Long userId,
            @Param("limit") int limit);

    List<RecommendationCandidateProjection> selectSimilarCandidates(
            @Param("movieId") Long movieId,
            @Param("limit") int limit);

    int insertBehaviorLog(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("behaviorType") String behaviorType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("traceId") String traceId,
            @Param("extraJson") String extraJson);
}
