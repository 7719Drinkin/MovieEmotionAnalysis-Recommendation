package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.module.admin.dto.UserRoleChangeRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.UserStatusChangeRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.UserAdminProjection;
import com.drinkindev.moviedataanalysis.module.admin.entity.UserBehaviorProjection;
import com.drinkindev.moviedataanalysis.module.admin.mapper.UserAdminMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.UserAdminService;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserAdminDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserAdminVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.UserBehaviorVO;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserAdminServiceImpl implements UserAdminService {

    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };
    private static final Set<String> USER_STATUSES = Set.of("ACTIVE", "DISABLED", "LOCKED");
    private static final Set<String> USER_ROLES = Set.of("USER", "ADMIN");
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DISABLED = "DISABLED";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER = "USER";
    private static final String TARGET_USER = "USER";

    private final UserAdminMapper userAdminMapper;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserAdminVO> pageUsers(
            String keyword,
            String status,
            String roleCode,
            Long pageNo,
            Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        String normalizedStatus = normalizeUserStatus(status);
        String normalizedRole = normalizeRoleOrNull(roleCode);
        String normalizedKeyword = normalizeOptional(keyword);
        long total = userAdminMapper.countUsers(normalizedKeyword, normalizedStatus, normalizedRole);
        List<UserAdminVO> records = userAdminMapper
                .selectUsers(normalizedKeyword, normalizedStatus, normalizedRole, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toListVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public UserAdminDetailVO getUserDetail(Long userId) {
        return toDetailVO(requireUser(userId));
    }

    @Override
    @Transactional
    public void enableUser(Long userId, UserStatusChangeRequest request) {
        updateUserStatus(userId, STATUS_ACTIVE, "ENABLE_USER", normalizeReason(request));
    }

    @Override
    @Transactional
    public void disableUser(Long userId, UserStatusChangeRequest request) {
        updateUserStatus(userId, STATUS_DISABLED, "DISABLE_USER", normalizeReason(request));
    }

    @Override
    @Transactional
    public void changeUserRole(Long userId, UserRoleChangeRequest request) {
        AuthenticatedUser operator = requireOperator();
        UserAdminProjection before = requireUser(userId);
        String targetRole = normalizeRequiredRole(request.targetRole());
        if (operator.userId().equals(userId) && ROLE_USER.equals(targetRole)) {
            throw new BusinessException(ErrorCode.COMMON_001, "不能将当前登录管理员降级为普通用户");
        }
        int updated = userAdminMapper.updateUserRole(userId, targetRole);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.USER_002);
        }
        UserAdminProjection after = requireUser(userId);
        insertAuditLog(
                operator,
                "CHANGE_USER_ROLE",
                userId,
                userSnapshot(before),
                withReason(userSnapshot(after), normalizeReason(request.reason())));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserBehaviorVO> pageUserBehaviors(
            Long userId,
            String behaviorType,
            String targetType,
            Long pageNo,
            Long pageSize) {
        requireUser(userId);
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        String normalizedBehaviorType = normalizeCodeFilter(behaviorType);
        String normalizedTargetType = normalizeCodeFilter(targetType);
        long total = userAdminMapper.countBehaviors(userId, normalizedBehaviorType, normalizedTargetType);
        List<UserBehaviorVO> records = userAdminMapper
                .selectBehaviors(userId, normalizedBehaviorType, normalizedTargetType, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toBehaviorVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    private void updateUserStatus(Long userId, String targetStatus, String actionType, String reason) {
        AuthenticatedUser operator = requireOperator();
        UserAdminProjection before = requireUser(userId);
        if (operator.userId().equals(userId) && !STATUS_ACTIVE.equals(targetStatus)) {
            throw new BusinessException(ErrorCode.COMMON_001, "不能禁用当前登录管理员");
        }
        int updated = userAdminMapper.updateUserStatus(userId, targetStatus);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.USER_002);
        }
        UserAdminProjection after = requireUser(userId);
        insertAuditLog(
                operator,
                actionType,
                userId,
                userSnapshot(before),
                withReason(userSnapshot(after), reason));
    }

    private AuthenticatedUser requireOperator() {
        return currentUserContext.currentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
    }

    private UserAdminProjection requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.USER_002);
        }
        UserAdminProjection user = userAdminMapper.selectUserById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_002);
        }
        return user;
    }

    private UserAdminVO toListVO(UserAdminProjection projection) {
        return UserAdminVO.builder()
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .email(maskEmail(projection.getEmail()))
                .phone(maskPhone(projection.getPhone()))
                .roleCode(projection.getRoleCode())
                .status(projection.getStatus())
                .reviewCount(valueOrZero(projection.getReviewCount()))
                .ratingCount(valueOrZero(projection.getRatingCount()))
                .favoriteCount(valueOrZero(projection.getFavoriteCount()))
                .topicCount(valueOrZero(projection.getTopicCount()))
                .behaviorCount(valueOrZero(projection.getBehaviorCount()))
                .lastLoginAt(projection.getLastLoginAt())
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private UserAdminDetailVO toDetailVO(UserAdminProjection projection) {
        return UserAdminDetailVO.builder()
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .bio(projection.getBio())
                .gender(projection.getGender())
                .birthday(projection.getBirthday())
                .email(projection.getEmail())
                .phone(projection.getPhone())
                .roleCode(projection.getRoleCode())
                .status(projection.getStatus())
                .favoriteGenres(parseFavoriteGenres(projection.getFavoriteGenresJson()))
                .reviewCount(valueOrZero(projection.getReviewCount()))
                .ratingCount(valueOrZero(projection.getRatingCount()))
                .favoriteCount(valueOrZero(projection.getFavoriteCount()))
                .topicCount(valueOrZero(projection.getTopicCount()))
                .behaviorCount(valueOrZero(projection.getBehaviorCount()))
                .lastLoginAt(projection.getLastLoginAt())
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private UserBehaviorVO toBehaviorVO(UserBehaviorProjection projection) {
        return UserBehaviorVO.builder()
                .behaviorId(projection.getBehaviorId())
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .behaviorType(projection.getBehaviorType())
                .targetType(projection.getTargetType())
                .targetId(projection.getTargetId())
                .traceId(projection.getTraceId())
                .extraJson(redactExtraJson(projection.getExtraJson()))
                .createdAt(projection.getCreatedAt())
                .build();
    }

    private String normalizeUserStatus(String status) {
        String normalized = normalizeCodeFilter(status);
        if (normalized != null && !USER_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "status 不合法");
        }
        return normalized;
    }

    private String normalizeRoleOrNull(String roleCode) {
        String normalized = normalizeCodeFilter(roleCode);
        if (normalized != null && !USER_ROLES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "roleCode 不合法");
        }
        return normalized;
    }

    private String normalizeRequiredRole(String roleCode) {
        String normalized = normalizeRoleOrNull(roleCode);
        if (normalized == null) {
            throw new BusinessException(ErrorCode.COMMON_001, "targetRole 不能为空");
        }
        return normalized;
    }

    private String normalizeCodeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeReason(UserStatusChangeRequest request) {
        return request == null ? null : normalizeReason(request.reason());
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        return reason.trim();
    }

    private long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    private List<String> parseFavoriteGenres(String favoriteGenresJson) {
        if (favoriteGenresJson == null || favoriteGenresJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(favoriteGenresJson, STRING_LIST_TYPE);
        } catch (JsonProcessingException exception) {
            return List.of();
        }
    }

    private String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return "***" + email.substring(Math.max(atIndex, 0));
        }
        return email.charAt(0) + "***" + email.substring(atIndex);
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        if (phone.length() <= 7) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private String redactExtraJson(String extraJson) {
        if (extraJson == null || extraJson.isBlank()) {
            return null;
        }
        return extraJson
                .replaceAll("(?i)(\"password\"\\s*:\\s*\")([^\"]*)(\")", "$1***$3")
                .replaceAll("(?i)(\"token\"\\s*:\\s*\")([^\"]*)(\")", "$1***$3")
                .replaceAll("(?i)(\"authorization\"\\s*:\\s*\")([^\"]*)(\")", "$1***$3");
    }

    private Map<String, Object> userSnapshot(UserAdminProjection projection) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("userId", projection.getUserId());
        snapshot.put("username", projection.getUsername());
        snapshot.put("roleCode", projection.getRoleCode());
        snapshot.put("status", projection.getStatus());
        snapshot.put("email", maskEmail(projection.getEmail()));
        snapshot.put("phone", maskPhone(projection.getPhone()));
        return snapshot;
    }

    private Map<String, Object> withReason(Map<String, Object> snapshot, String reason) {
        snapshot.put("reason", reason == null ? "" : reason);
        return snapshot;
    }

    private void insertAuditLog(
            AuthenticatedUser operator,
            String actionType,
            Long targetId,
            Map<String, ?> before,
            Map<String, ?> after) {
        userAdminMapper.insertAuditLog(
                idGenerator.nextId(),
                operator.userId(),
                operator.roleCode() == null ? ROLE_ADMIN : operator.roleCode(),
                actionType,
                TARGET_USER,
                targetId,
                toJson(before),
                toJson(after),
                TraceIdContext.getTraceId());
    }

    private String toJson(Map<String, ?> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "审计日志序列化失败");
        }
    }
}
