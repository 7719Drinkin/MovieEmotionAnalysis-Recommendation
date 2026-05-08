package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record TopicAuditVO(
        @JsonSerialize(using = ToStringSerializer.class)
        Long topicId,
        @JsonSerialize(using = ToStringSerializer.class)
        Long userId,
        String username,
        String nickname,
        String avatarUrl,
        String title,
        String content,
        List<String> imageUrls,
        String auditStatus,
        String status,
        Integer likeCount,
        Integer commentCount,
        Integer favoriteCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
