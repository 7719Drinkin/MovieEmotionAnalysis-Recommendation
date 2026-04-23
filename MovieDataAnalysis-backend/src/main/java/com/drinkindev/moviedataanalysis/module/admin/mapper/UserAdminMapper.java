package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.UserAdminProjection;
import com.drinkindev.moviedataanalysis.module.admin.entity.UserBehaviorProjection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface UserAdminMapper {

    long countUsers(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("roleCode") String roleCode);

    List<UserAdminProjection> selectUsers(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("roleCode") String roleCode,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    UserAdminProjection selectUserById(@Param("userId") Long userId);

    int updateUserStatus(
            @Param("userId") Long userId,
            @Param("status") String status);

    int updateUserRole(
            @Param("userId") Long userId,
            @Param("roleCode") String roleCode);

    long countBehaviors(
            @Param("userId") Long userId,
            @Param("behaviorType") String behaviorType,
            @Param("targetType") String targetType);

    List<UserBehaviorProjection> selectBehaviors(
            @Param("userId") Long userId,
            @Param("behaviorType") String behaviorType,
            @Param("targetType") String targetType,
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
