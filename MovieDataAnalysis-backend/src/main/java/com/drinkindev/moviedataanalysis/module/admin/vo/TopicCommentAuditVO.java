package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record TopicCommentAuditVO(
        @JsonSerialize(using = ToStringSerializer.class)
        Long commentId,
        @JsonSerialize(using = ToStringSerializer.class)
        Long topicId,
        String topicTitle,
        @JsonSerialize(using = ToStringSerializer.class)
        Long parentCommentId,
        @JsonSerialize(using = ToStringSerializer.class)
        Long userId,
        String username,
        String nickname,
        String avatarUrl,
        String content,
        List<String> imageUrls,
        String auditStatus,
        Integer likeCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
