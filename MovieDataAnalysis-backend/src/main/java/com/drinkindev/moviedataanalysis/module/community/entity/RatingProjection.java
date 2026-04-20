package com.drinkindev.moviedataanalysis.module.community.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RatingProjection {

    private Long ratingId;

    private Long movieId;

    private Long userId;

    private BigDecimal score;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
