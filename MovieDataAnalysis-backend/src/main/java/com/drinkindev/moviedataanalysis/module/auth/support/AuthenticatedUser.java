package com.drinkindev.moviedataanalysis.module.auth.support;

import java.time.Instant;

public record AuthenticatedUser(
        Long userId,
        String username,
        String roleCode,
        String status,
        String tokenId,
        Instant expiresAt
) {
}
