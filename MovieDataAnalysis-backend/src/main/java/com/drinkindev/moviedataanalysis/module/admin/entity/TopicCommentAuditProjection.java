package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TopicCommentAuditProjection {

    private Long commentId;

    private Long topicId;

    private String topicTitle;

    private Long parentCommentId;

    private Long userId;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String content;

    private String imageUrlsCsv;

    private String auditStatus;

    private Integer likeCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
