package com.drinkindev.moviedataanalysis.module.auth.security;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.constant.HttpHeaderConstants;
import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.JwtClaims;
import com.drinkindev.moviedataanalysis.module.auth.support.JwtTokenService;
import com.drinkindev.moviedataanalysis.module.user.entity.UserAccountProjection;
import com.drinkindev.moviedataanalysis.module.user.mapper.UserAccountMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenService jwtTokenService;
    private final CacheClient cacheClient;
    private final UserAccountMapper userAccountMapper;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            JwtTokenService jwtTokenService,
            CacheClient cacheClient,
            UserAccountMapper userAccountMapper,
            ObjectMapper objectMapper) {
        this.jwtTokenService = jwtTokenService;
        this.cacheClient = cacheClient;
        this.userAccountMapper = userAccountMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            JwtClaims claims = jwtTokenService.parseAndValidate(token, JwtTokenService.TOKEN_TYPE_ACCESS);
            if (cacheClient.get(RedisKeys.authBlacklist(claims.tokenId())) != null) {
                throw new BusinessException(ErrorCode.AUTH_001);
            }
            UserAccountProjection user = userAccountMapper.selectCurrentUser(claims.userId());
            if (user == null || !STATUS_ACTIVE.equals(user.getStatus())) {
                throw new BusinessException(ErrorCode.AUTH_001);
            }

            AuthenticatedUser principal = new AuthenticatedUser(
                    user.getUserId(),
                    user.getUsername(),
                    user.getRoleCode(),
                    user.getStatus(),
                    claims.tokenId(),
                    claims.expiresAt());
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    token,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRoleCode())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (BusinessException exception) {
            SecurityContextHolder.clearContext();
            writeFailure(response, exception);
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String headerValue = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (headerValue == null || !headerValue.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = headerValue.substring(BEARER_PREFIX.length()).trim();
        return token.isBlank() ? null : token;
    }

    private void writeFailure(HttpServletResponse response, BusinessException exception) throws IOException {
        response.setStatus(exception.getErrorCode().getHttpStatus().value());
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaderConstants.TRACE_ID, requestTraceId());
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.failure(exception.getErrorCode(), exception.getMessage())));
    }

    private String requestTraceId() {
        return com.drinkindev.moviedataanalysis.common.util.TraceIdContext.getTraceId();
    }
}
