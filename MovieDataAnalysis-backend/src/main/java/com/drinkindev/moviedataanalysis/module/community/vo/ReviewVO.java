package com.drinkindev.moviedataanalysis.module.community.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ReviewVO {

    private Long reviewId;

    private Long movieId;

    private String movieTitle;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String content;

    @Builder.Default
    private List<String> imageUrls = Collections.emptyList();

    private BigDecimal score;

    private String sentimentLabel;

    private Integer likeCount;

    @Builder.Default
    private Boolean likedByCurrentUser = false;

    private LocalDateTime createdAt;
}
