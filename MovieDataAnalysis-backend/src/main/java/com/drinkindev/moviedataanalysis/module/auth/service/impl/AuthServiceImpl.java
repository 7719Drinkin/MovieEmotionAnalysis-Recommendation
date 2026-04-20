package com.drinkindev.moviedataanalysis.module.auth.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.config.properties.JwtProperties;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.auth.dto.LoginRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.LogoutRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.RefreshTokenRequest;
import com.drinkindev.moviedataanalysis.module.auth.dto.RegisterRequest;
import com.drinkindev.moviedataanalysis.module.auth.service.AuthService;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.auth.support.JwtClaims;
import com.drinkindev.moviedataanalysis.module.auth.support.JwtTokenService;
import com.drinkindev.moviedataanalysis.module.auth.vo.AuthUserVO;
import com.drinkindev.moviedataanalysis.module.auth.vo.LoginResponseVO;
import com.drinkindev.moviedataanalysis.module.auth.vo.TokenPairVO;
import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountAuthProjection;
import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountProjection;
import com.drinkindev.moviedataanalysis.module.user.mapper.UserAccountMapper;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String ROLE_USER = "USER";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final int MAX_LOGIN_FAILURES = 5;

    private final UserAccountMapper userAccountMapper;
    private final IdGenerator idGenerator;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;
    private final CacheClient cacheClient;
    private final CurrentUserContext currentUserContext;

    @Override
    @Transactional
    public AuthUserVO register(RegisterRequest request) {
        String username = normalizeRequired(request.username(), "username");
        String nickname = normalizeOptional(request.nickname());
        String email = normalizeOptional(request.email());
        String phone = normalizeOptional(request.phone());
        if (userAccountMapper.countByUniqueFields(username, email, phone) > 0) {
            throw new BusinessException(ErrorCode.COMMON_003, "用户名、邮箱或手机号已被注册");
        }

        long userId = idGenerator.nextId();
        userAccountMapper.insertAccount(
                userId,
                username,
                passwordEncoder.encode(request.password()),
                email,
                phone,
                ROLE_USER,
                STATUS_ACTIVE);
        userAccountMapper.insertProfile(userId, nickname == null ? username : nickname);
        UserAccountProjection user = userAccountMapper.selectCurrentUser(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "注册用户读取失败");
        }
        return toVO(user);
    }

    @Override
    @Transactional
    public LoginResponseVO login(LoginRequest request) {
        String account = normalizeRequired(request.account(), "account");
        String loginFailKey = RedisKeys.authLoginFail(account.toLowerCase());
        Object failValue = cacheClient.get(loginFailKey);
        long failCount = parseFailCount(failValue);
        if (failCount >= MAX_LOGIN_FAILURES) {
            throw new BusinessException(ErrorCode.AUTH_001, "登录失败次数过多，请稍后再试");
        }

        UserAccountAuthProjection user = userAccountMapper.selectAuthUserByAccount(account);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            cacheClient.increment(loginFailKey, CacheTtlConstants.AUTH_LOGIN_FAIL);
            throw new BusinessException(ErrorCode.AUTH_001, "账号或密码错误");
        }
        requireActive(user);
        cacheClient.delete(loginFailKey);
        userAccountMapper.updateLastLoginAt(user.getUserId());

        TokenPairVO tokenPair = issueAndStoreTokenPair(user);
        return LoginResponseVO.builder()
                .tokenPair(tokenPair)
                .user(toVO(user))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TokenPairVO refresh(RefreshTokenRequest request) {
        JwtClaims claims = jwtTokenService.parseAndValidate(request.refreshToken(), JwtTokenService.TOKEN_TYPE_REFRESH);
        String refreshKey = RedisKeys.authRefresh(claims.tokenId());
        if (cacheClient.get(refreshKey) == null) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }

        UserAccountProjection user = userAccountMapper.selectCurrentUser(claims.userId());
        if (user == null) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }
        requireActive(user);
        cacheClient.delete(refreshKey);
        return issueAndStoreTokenPair(user);
    }

    @Override
    public void logout(LogoutRequest request) {
        AuthenticatedUser currentUser = currentUserContext.currentUser().orElseThrow(
                () -> new BusinessException(ErrorCode.AUTH_001));
        Duration accessTtl = Duration.between(java.time.Instant.now(), currentUser.expiresAt());
        if (!accessTtl.isNegative() && !accessTtl.isZero()) {
            cacheClient.put(RedisKeys.authBlacklist(currentUser.tokenId()), "1", accessTtl);
        }
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            try {
                JwtClaims claims = jwtTokenService.parseAndValidate(
                        request.refreshToken(),
                        JwtTokenService.TOKEN_TYPE_REFRESH);
                cacheClient.delete(RedisKeys.authRefresh(claims.tokenId()));
            } catch (BusinessException ignored) {
                // Logout must remain idempotent even if the client has already lost or rotated the refresh token.
            }
        }
    }

    private TokenPairVO issueAndStoreTokenPair(UserAccountProjection user) {
        TokenPairVO tokenPair = jwtTokenService.issueTokenPair(user);
        JwtClaims refreshClaims = jwtTokenService.parseAndValidate(
                tokenPair.getRefreshToken(),
                JwtTokenService.TOKEN_TYPE_REFRESH);
        cacheClient.put(
                RedisKeys.authRefresh(refreshClaims.tokenId()),
                String.valueOf(user.getUserId()),
                jwtProperties.getRefreshTokenTtl());
        return tokenPair;
    }

    private void requireActive(UserAccountProjection user) {
        if (!STATUS_ACTIVE.equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_001);
        }
    }

    private AuthUserVO toVO(UserAccountProjection projection) {
        return AuthUserVO.builder()
                .userId(projection.getUserId())
                .username(projection.getUsername())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .roleCode(projection.getRoleCode())
                .status(projection.getStatus())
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

    private long parseFailCount(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return 0L;
            }
        }
        return 0L;
    }
}
