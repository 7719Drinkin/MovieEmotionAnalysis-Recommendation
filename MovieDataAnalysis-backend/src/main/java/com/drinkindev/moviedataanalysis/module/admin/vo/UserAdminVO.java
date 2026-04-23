package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Builder;

@Builder
public record UserAdminVO(
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String username,
        String nickname,
        String avatarUrl,
        String email,
        String phone,
        String roleCode,
        String status,
        Long reviewCount,
        Long ratingCount,
        Long favoriteCount,
        Long topicCount,
        Long behaviorCount,
        String lastLoginAt,
        String createdAt,
        String updatedAt) {
}
