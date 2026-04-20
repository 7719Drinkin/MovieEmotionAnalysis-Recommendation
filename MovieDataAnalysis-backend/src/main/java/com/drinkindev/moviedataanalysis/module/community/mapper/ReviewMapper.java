package com.drinkindev.moviedataanalysis.module.community.mapper;

import com.drinkindev.moviedataanalysis.module.community.entity.RatingProjection;
import com.drinkindev.moviedataanalysis.module.community.entity.ReviewMediaInsertRow;
import com.drinkindev.moviedataanalysis.module.community.entity.ReviewProjection;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface ReviewMapper {

    long countOnlineMovie(@Param("movieId") Long movieId);

    long countApprovedByMovieId(@Param("movieId") Long movieId);

    List<ReviewProjection> selectApprovedByMovieId(
            @Param("movieId") Long movieId,
            @Param("sortType") String sortType,
            @Param("currentUserId") Long currentUserId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    List<ReviewProjection> selectHotReviews(
            @Param("movieId") Long movieId,
            @Param("currentUserId") Long currentUserId,
            @Param("limit") int limit);

    RatingProjection selectActiveRating(
            @Param("movieId") Long movieId,
            @Param("userId") Long userId);

    int upsertRating(
            @Param("id") Long id,
            @Param("movieId") Long movieId,
            @Param("userId") Long userId,
            @Param("score") BigDecimal score);

    int ensureRatingSummary(@Param("movieId") Long movieId);

    int refreshRatingSummary(@Param("movieId") Long movieId);

    int insertReview(
            @Param("id") Long id,
            @Param("movieId") Long movieId,
            @Param("userId") Long userId,
            @Param("score") BigDecimal score,
            @Param("content") String content,
            @Param("auditStatus") String auditStatus);

    int insertReviewMedia(@Param("rows") List<ReviewMediaInsertRow> rows);

    Long selectApprovedReviewMovieId(@Param("reviewId") Long reviewId);

    int insertReviewLike(
            @Param("id") Long id,
            @Param("reviewId") Long reviewId,
            @Param("userId") Long userId);

    int deleteReviewLike(
            @Param("reviewId") Long reviewId,
            @Param("userId") Long userId);

    int incrementReviewLikeCount(@Param("reviewId") Long reviewId);

    int decrementReviewLikeCount(@Param("reviewId") Long reviewId);

    int insertBehaviorLog(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("behaviorType") String behaviorType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("traceId") String traceId,
            @Param("extraJson") String extraJson);
}
