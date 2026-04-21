package com.drinkindev.moviedataanalysis.module.admin.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record ReviewAuditVO(
        Long reviewId,
        Long movieId,
        String movieTitle,
        Long userId,
        String username,
        String nickname,
        String avatarUrl,
        String content,
        List<String> imageUrls,
        BigDecimal score,
        String sentimentLabel,
        Integer likeCount,
        String auditStatus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
