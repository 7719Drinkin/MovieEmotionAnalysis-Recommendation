package com.drinkindev.moviedataanalysis.module.auth.support;

import java.time.Instant;

public record JwtClaims(
        Long userId,
        String username,
        String roleCode,
        String status,
        String tokenType,
        String tokenId,
        Instant issuedAt,
        Instant expiresAt
) {
}
