package com.drinkindev.moviedataanalysis.module.user.mapper;

import com.drinkindev.moviedataanalysis.module.user.entity.UserProfileProjection;
import com.drinkindev.moviedataanalysis.module.user.entity.UserRatingProjection;
import com.drinkindev.moviedataanalysis.module.user.entity.UserReviewProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface UserCenterMapper {

    UserProfileProjection selectProfile(@Param("userId") Long userId);

    String selectPasswordHash(@Param("userId") Long userId);

    long countUniqueContacts(
            @Param("userId") Long userId,
            @Param("email") String email,
            @Param("phone") String phone);

    int updateAccountContacts(
            @Param("userId") Long userId,
            @Param("email") String email,
            @Param("phone") String phone);

    int updateProfile(
            @Param("userId") Long userId,
            @Param("nickname") String nickname,
            @Param("avatarUrl") String avatarUrl,
            @Param("bio") String bio,
            @Param("gender") String gender,
            @Param("birthday") java.time.LocalDate birthday);

    int updatePasswordHash(
            @Param("userId") Long userId,
            @Param("passwordHash") String passwordHash);

    long countReviews(
            @Param("userId") Long userId,
            @Param("auditStatus") String auditStatus);

    List<UserReviewProjection> selectReviews(
            @Param("userId") Long userId,
            @Param("auditStatus") String auditStatus,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    long countRatings(@Param("userId") Long userId);

    List<UserRatingProjection> selectRatings(
            @Param("userId") Long userId,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    int insertAuditLog(
            @Param("id") Long id,
            @Param("operatorUserId") Long operatorUserId,
            @Param("operatorRole") String operatorRole,
            @Param("actionType") String actionType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("beforeJson") String beforeJson,
            @Param("afterJson") String afterJson,
            @Param("traceId") String traceId);
}
