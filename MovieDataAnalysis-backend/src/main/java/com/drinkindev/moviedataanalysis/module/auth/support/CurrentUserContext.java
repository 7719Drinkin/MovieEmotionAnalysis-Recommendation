package com.drinkindev.moviedataanalysis.module.auth.support;

import com.drinkindev.moviedataanalysis.common.constant.HttpHeaderConstants;
import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUserContext {

    public static final long DEV_USER_ID = 1L;

    private final HttpServletRequest servletRequest;

    public Optional<Long> currentUserId() {
        String headerValue = servletRequest.getHeader(HttpHeaderConstants.USER_ID);
        if (headerValue == null || headerValue.isBlank()) {
            return Optional.empty();
        }
        try {
            long userId = Long.parseLong(headerValue.trim());
            if (userId < 1) {
                throw new NumberFormatException("user id must be positive");
            }
            return Optional.of(userId);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ErrorCode.AUTH_001, "X-User-Id 请求头不合法");
        }
    }

    public long currentUserIdOrDevDefault() {
        return currentUserId().orElse(DEV_USER_ID);
    }
}
