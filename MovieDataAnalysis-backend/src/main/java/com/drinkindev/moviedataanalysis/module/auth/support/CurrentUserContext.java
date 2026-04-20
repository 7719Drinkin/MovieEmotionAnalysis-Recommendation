package com.drinkindev.moviedataanalysis.module.auth.support;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserContext {

    public Optional<AuthenticatedUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public Optional<Long> currentUserId() {
        return currentUser().map(AuthenticatedUser::userId);
    }

    public long requireCurrentUserId() {
        return currentUserId().orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
    }
}
