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
public class TopicCommentVO {

    private Long commentId;

    private Long topicId;

    private Long parentCommentId;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String content;

    private Integer likeCount;

    private String createdAt;

    private String updatedAt;
}
