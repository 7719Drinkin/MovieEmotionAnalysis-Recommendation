package com.drinkindev.moviedataanalysis.module.community.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TopicProjection {

    private Long topicId;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String title;

    private String content;

    private String imageUrlsCsv;

    private String auditStatus;

    private String status;

    private Integer likeCount;

    private Integer commentCount;

    private Integer favoriteCount;

    private Boolean likedByCurrentUser;

    private Boolean favoritedByCurrentUser;

    private String createdAt;

    private String updatedAt;
}
