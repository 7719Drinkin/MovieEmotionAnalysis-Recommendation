package com.drinkindev.moviedataanalysis.module.user.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserReviewProjection {

    private Long reviewId;

    private Long movieId;

    private String movieTitle;

    private String posterUrl;

    private String content;

    private String imageUrlsCsv;

    private BigDecimal score;

    private String sentimentLabel;

    private Integer likeCount;

    private String auditStatus;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
