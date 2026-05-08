package com.drinkindev.moviedataanalysis.module.community.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TopicCommentProjection {

    private Long commentId;

    private Long topicId;

    private Long parentCommentId;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String content;

    private String imageUrlsCsv;

    private String auditStatus;

    private Integer likeCount;

    private Boolean likedByCurrentUser;

    private String createdAt;

    private String updatedAt;
}
