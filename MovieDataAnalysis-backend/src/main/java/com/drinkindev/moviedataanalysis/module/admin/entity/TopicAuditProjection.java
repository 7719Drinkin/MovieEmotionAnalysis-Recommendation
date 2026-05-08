package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TopicAuditProjection {

    private Long topicId;

    private Long userId;

    private String username;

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

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
