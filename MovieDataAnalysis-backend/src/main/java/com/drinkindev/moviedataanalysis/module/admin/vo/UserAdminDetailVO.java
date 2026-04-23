package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;

@Builder
public record UserAdminDetailVO(
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String username,
        String nickname,
        String avatarUrl,
        String bio,
        String gender,
        LocalDate birthday,
        String email,
        String phone,
        String roleCode,
        String status,
        List<String> favoriteGenres,
        Long reviewCount,
        Long ratingCount,
        Long favoriteCount,
        Long topicCount,
        Long behaviorCount,
        String lastLoginAt,
        String createdAt,
        String updatedAt) {
}
