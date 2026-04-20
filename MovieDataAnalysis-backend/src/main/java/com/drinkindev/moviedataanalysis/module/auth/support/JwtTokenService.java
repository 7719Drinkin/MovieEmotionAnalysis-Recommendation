package com.drinkindev.moviedataanalysis.module.auth.support;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.config.properties.JwtProperties;
import com.drinkindev.moviedataanalysis.module.auth.vo.TokenPairVO;
import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountProjection;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenService {

    public static final String TOKEN_TYPE_ACCESS = "access";
    public static final String TOKEN_TYPE_REFRESH = "refresh";

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String JWT_ALGORITHM = "HS256";
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final JwtProperties jwtProperties;
    private final ObjectMapper objectMapper;
    private final Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
    private final Base64.Decoder decoder = Base64.getUrlDecoder();

    public JwtTokenService(JwtProperties jwtProperties, ObjectMapper objectMapper) {
        this.jwtProperties = jwtProperties;
        this.objectMapper = objectMapper;
    }

    public TokenPairVO issueTokenPair(UserAccountProjection user) {
        String accessToken = issueToken(user, TOKEN_TYPE_ACCESS, jwtProperties.getAccessTokenTtl());
        String refreshToken = issueToken(user, TOKEN_TYPE_REFRESH, jwtProperties.getRefreshTokenTtl());
        return TokenPairVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtProperties.getAccessTokenTtl().toSeconds())
                .build();
    }

    public JwtClaims parseAndValidate(String token, String expectedTokenType) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }

        Map<String, Object> header = readJson(parts[0]);
        if (!JWT_ALGORITHM.equals(header.get("alg"))) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }

        String signingInput = parts[0] + "." + parts[1];
        String expectedSignature = sign(signingInput);
        if (!constantTimeEquals(expectedSignature, parts[2])) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }

        Map<String, Object> claims = readJson(parts[1]);
        String issuer = asString(claims.get("iss"));
        String tokenType = asString(claims.get("typ"));
        if (!jwtProperties.getIssuer().equals(issuer) || !expectedTokenType.equals(tokenType)) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }

        Instant expiresAt = Instant.ofEpochSecond(asLong(claims.get("exp")));
        if (!expiresAt.isAfter(Instant.now())) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }

        return new JwtClaims(
                asLong(claims.get("sub")),
                asString(claims.get("username")),
                asString(claims.get("role")),
                asString(claims.get("status")),
                tokenType,
                asString(claims.get("jti")),
                Instant.ofEpochSecond(asLong(claims.get("iat"))),
                expiresAt);
    }

    public Duration remainingTtl(JwtClaims claims) {
        return Duration.between(Instant.now(), claims.expiresAt());
    }

    private String issueToken(UserAccountProjection user, String tokenType, Duration ttl) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(ttl);

        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", JWT_ALGORITHM);
        header.put("typ", "JWT");

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("iss", jwtProperties.getIssuer());
        claims.put("sub", user.getUserId());
        claims.put("username", user.getUsername());
        claims.put("role", user.getRoleCode());
        claims.put("status", user.getStatus());
        claims.put("typ", tokenType);
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("iat", now.getEpochSecond());
        claims.put("exp", expiresAt.getEpochSecond());

        String signingInput = encodeJson(header) + "." + encodeJson(claims);
        return signingInput + "." + sign(signingInput);
    }

    private String encodeJson(Map<String, Object> value) {
        try {
            return encoder.encodeToString(objectMapper.writeValueAsBytes(value));
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "JWT 序列化失败");
        }
    }

    private Map<String, Object> readJson(String encoded) {
        try {
            return objectMapper.readValue(decoder.decode(encoded), MAP_TYPE);
        } catch (RuntimeException | IOException exception) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }
    }

    private String sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return encoder.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "JWT 签名失败");
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        return MessageDigestTiming.safeEquals(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }

    private String asString(Object value) {
        if (value == null) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }
        return String.valueOf(value);
    }

    private Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(asString(value));
        } catch (NumberFormatException exception) {
            throw new BusinessException(ErrorCode.AUTH_001);
        }
    }
}
