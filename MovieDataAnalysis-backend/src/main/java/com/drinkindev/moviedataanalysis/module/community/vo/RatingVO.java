package com.drinkindev.moviedataanalysis.module.community.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RatingVO {

    private Long ratingId;

    private Long movieId;

    private Long userId;

    private BigDecimal score;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
