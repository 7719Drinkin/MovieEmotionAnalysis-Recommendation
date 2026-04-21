package com.drinkindev.moviedataanalysis.module.user.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRatingProjection {

    private Long ratingId;

    private Long movieId;

    private String movieTitle;

    private String posterUrl;

    private BigDecimal score;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
