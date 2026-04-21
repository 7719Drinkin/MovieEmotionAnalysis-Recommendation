package com.drinkindev.moviedataanalysis.module.user.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record UserReviewVO(
        Long reviewId,
        Long movieId,
        String movieTitle,
        String posterUrl,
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
