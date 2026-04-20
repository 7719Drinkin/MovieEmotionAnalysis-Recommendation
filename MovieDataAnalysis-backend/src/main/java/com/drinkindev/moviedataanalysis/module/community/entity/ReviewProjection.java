package com.drinkindev.moviedataanalysis.module.community.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewProjection {

    private Long reviewId;

    private Long movieId;

    private String movieTitle;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String content;

    private String imageUrlsCsv;

    private BigDecimal score;

    private String sentimentLabel;

    private Integer likeCount;

    private Boolean likedByCurrentUser;

    private LocalDateTime createdAt;
}
