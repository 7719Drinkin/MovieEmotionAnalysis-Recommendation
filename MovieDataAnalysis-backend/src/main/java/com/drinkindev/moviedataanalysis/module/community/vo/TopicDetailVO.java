package com.drinkindev.moviedataanalysis.module.community.vo;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class TopicDetailVO {

    private Long topicId;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String title;

    private String content;

    private Integer likeCount;

    private Integer commentCount;

    private Integer favoriteCount;

    private Boolean likedByCurrentUser;

    private Boolean favoritedByCurrentUser;

    private String createdAt;

    private String updatedAt;
}
