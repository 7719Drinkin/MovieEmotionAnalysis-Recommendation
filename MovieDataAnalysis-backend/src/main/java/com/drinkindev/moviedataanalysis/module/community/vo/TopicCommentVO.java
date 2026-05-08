package com.drinkindev.moviedataanalysis.module.community.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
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
public class TopicCommentVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long commentId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long topicId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentCommentId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String content;

    @Builder.Default
    private List<String> imageUrls = Collections.emptyList();

    private Integer likeCount;

    private Boolean likedByCurrentUser;

    private String createdAt;

    private String updatedAt;
}
