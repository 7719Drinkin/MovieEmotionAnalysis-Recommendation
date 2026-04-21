package com.drinkindev.moviedataanalysis.module.user.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record UserRatingVO(
        Long ratingId,
        Long movieId,
        String movieTitle,
        String posterUrl,
        BigDecimal score,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
