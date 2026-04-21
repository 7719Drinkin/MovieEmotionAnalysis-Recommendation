package com.drinkindev.moviedataanalysis.module.user.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.user.dto.ChangePasswordRequest;
import com.drinkindev.moviedataanalysis.module.user.dto.UpdateProfileRequest;
import com.drinkindev.moviedataanalysis.module.user.entity.UserProfileProjection;
import com.drinkindev.moviedataanalysis.module.user.entity.UserRatingProjection;
import com.drinkindev.moviedataanalysis.module.user.entity.UserReviewProjection;
import com.drinkindev.moviedataanalysis.module.user.mapper.UserCenterMapper;
import com.drinkindev.moviedataanalysis.module.user.service.UserCenterService;
import com.drinkindev.moviedataanalysis.module.user.vo.UserProfileVO;
import com.drinkindev.moviedataanalysis.module.user.vo.UserRatingVO;
import com.drinkindev.moviedataanalysis.module.user.vo.UserReviewVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserCenterServiceImpl implements UserCenterService {

    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };
    private static final Set<String> REVIEW_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED");
    private static final String TARGET_USER = "USER";
    private static final String ACTION_UPDATE_PROFILE = "UPDATE_PROFILE";
    private static final String ACTION_CHANGE_PASSWORD = "CHANGE_PASSWORD";

    private final UserCenterMapper userCenterMapper;
    private final CurrentUserContext currentUserContext;
    private final PasswordEncoder passwordEncoder;
    private final CacheClient cacheClient;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public UserProfileVO getProfile() {
        return toProfileVO(requireProfile(currentUserContext.requireCurrentUserId()));
    }

    @Override
    @Transactional
    public UserProfileVO updateProfile(UpdateProfileRequest request) {
        long userId = currentUserContext.requireCurrentUserId();
        UserProfileProjection before = requireProfile(userId);
        String nickname = normalizeRequired(request.nickname(), "nickname");
        String avatarUrl = normalizeOptional(request.avatarUrl());
        String bio = normalizeOptional(request.bio());
        String gender = normalizeOptional(request.gender());
        LocalDate birthday = normalizeBirthday(request.birthday());
        String email = normalizeOptional(request.email());
        String phone = normalizeOptional(request.phone());

        if ((email != null || phone != null) && userCenterMapper.countUniqueContacts(userId, email, phone) > 0) {
            throw new BusinessException(ErrorCode.COMMON_003, "邮箱或手机号已被其他账号使用");
        }

        int accountUpdated = userCenterMapper.updateAccountContacts(userId, email, phone);
        int profileUpdated = userCenterMapper.updateProfile(userId, nickname, avatarUrl, bio, gender, birthday);
        if (accountUpdated == 0 || profileUpdated == 0) {
            throw new BusinessException(ErrorCode.USER_001);
        }

        UserProfileProjection after = requireProfile(userId);
        insertAuditLog(userId, before.getRoleCode(), ACTION_UPDATE_PROFILE, profileSnapshot(before), profileSnapshot(after));
        return toProfileVO(after);
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        AuthenticatedUser currentUser = currentUserContext.currentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
        String oldPassword = normalizeRequired(request.oldPassword(), "oldPassword");
        String newPassword = normalizeRequired(request.newPassword(), "newPassword");
        String confirmPassword = normalizeRequired(request.confirmPassword(), "confirmPassword");
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.COMMON_001, "两次输入的新密码不一致");
        }
        if (oldPassword.equals(newPassword)) {
            throw new BusinessException(ErrorCode.COMMON_001, "新密码不能与原密码相同");
        }
        validatePassword(newPassword);

        String passwordHash = userCenterMapper.selectPasswordHash(currentUser.userId());
        if (passwordHash == null || !passwordEncoder.matches(oldPassword, passwordHash)) {
            throw new BusinessException(ErrorCode.AUTH_001, "原密码不正确");
        }
        int updated = userCenterMapper.updatePasswordHash(currentUser.userId(), passwordEncoder.encode(newPassword));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.USER_001);
        }
        blacklistCurrentAccessToken(currentUser);
        insertAuditLog(
                currentUser.userId(),
                currentUser.roleCode(),
                ACTION_CHANGE_PASSWORD,
                Map.of("passwordHashChanged", false),
                Map.of("passwordHashChanged", true));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserReviewVO> pageMyReviews(String auditStatus, Long pageNo, Long pageSize) {
        long userId = currentUserContext.requireCurrentUserId();
        String normalizedStatus = normalizeReviewStatus(auditStatus);
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        long total = userCenterMapper.countReviews(userId, normalizedStatus);
        List<UserReviewVO> records = userCenterMapper
                .selectReviews(userId, normalizedStatus, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toReviewVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserRatingVO> pageMyRatings(Long pageNo, Long pageSize) {
        long userId = currentUserContext.requireCurrentUserId();
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        long total = userCenterMapper.countRatings(userId);
        List<UserRatingVO> records = userCenterMapper
                .selectRatings(userId, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toRatingVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    private UserProfileProjection requireProfile(long userId) {
        UserProfileProjection profile = userCenterMapper.selectProfile(userId);
        if (profile == null) {
            throw new BusinessException(ErrorCode.USER_001);
        }
        return profile;
    }

    private UserProfileVO toProfileVO(UserProfileProjection projection) {
        return UserProfileVO.builder()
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
                .reviewCount(projection.getReviewCount() == null ? 0 : projection.getReviewCount())
                .ratingCount(projection.getRatingCount() == null ? 0 : projection.getRatingCount())
                .favoriteCount(projection.getFavoriteCount() == null ? 0 : projection.getFavoriteCount())
                .build();
    }

    private UserReviewVO toReviewVO(UserReviewProjection projection) {
        return UserReviewVO.builder()
                .reviewId(projection.getReviewId())
                .movieId(projection.getMovieId())
                .movieTitle(projection.getMovieTitle())
                .posterUrl(projection.getPosterUrl())
                .content(projection.getContent())
                .imageUrls(splitCsv(projection.getImageUrlsCsv()))
                .score(projection.getScore())
                .sentimentLabel(projection.getSentimentLabel())
                .likeCount(projection.getLikeCount() == null ? 0 : projection.getLikeCount())
                .auditStatus(projection.getAuditStatus())
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private UserRatingVO toRatingVO(UserRatingProjection projection) {
        return UserRatingVO.builder()
                .ratingId(projection.getRatingId())
                .movieId(projection.getMovieId())
                .movieTitle(projection.getMovieTitle())
                .posterUrl(projection.getPosterUrl())
                .score(projection.getScore())
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private String normalizeRequired(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, field + " 不能为空");
        }
        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private LocalDate normalizeBirthday(LocalDate birthday) {
        if (birthday != null && birthday.isAfter(LocalDate.now())) {
            throw new BusinessException(ErrorCode.COMMON_001, "birthday 不能晚于当前日期");
        }
        return birthday;
    }

    private void validatePassword(String password) {
        if (password.length() < 8 || password.length() > 20) {
            throw new BusinessException(ErrorCode.COMMON_001, "新密码长度必须为 8 到 20 位");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new BusinessException(ErrorCode.COMMON_001, "新密码必须同时包含字母和数字");
        }
    }

    private String normalizeReviewStatus(String auditStatus) {
        if (auditStatus == null || auditStatus.isBlank()) {
            return null;
        }
        String normalized = auditStatus.trim().toUpperCase();
        if (!REVIEW_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "auditStatus 不合法");
        }
        return normalized;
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

    private List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }

    private Map<String, Object> profileSnapshot(UserProfileProjection projection) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("userId", projection.getUserId());
        snapshot.put("nickname", projection.getNickname());
        snapshot.put("avatarUrl", projection.getAvatarUrl());
        snapshot.put("bio", projection.getBio());
        snapshot.put("gender", projection.getGender());
        snapshot.put("birthday", projection.getBirthday());
        snapshot.put("email", projection.getEmail());
        snapshot.put("phone", projection.getPhone());
        return snapshot;
    }

    private void insertAuditLog(
            Long userId,
            String roleCode,
            String actionType,
            Map<String, ?> before,
            Map<String, ?> after) {
        userCenterMapper.insertAuditLog(
                idGenerator.nextId(),
                userId,
                roleCode == null ? "USER" : roleCode,
                actionType,
                TARGET_USER,
                userId,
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

    private void blacklistCurrentAccessToken(AuthenticatedUser currentUser) {
        if (currentUser.tokenId() == null || currentUser.expiresAt() == null) {
            return;
        }
        Duration ttl = Duration.between(Instant.now(), currentUser.expiresAt());
        if (!ttl.isNegative() && !ttl.isZero()) {
            cacheClient.put(RedisKeys.authBlacklist(currentUser.tokenId()), "1", ttl);
        }
    }
}
