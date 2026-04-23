package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Builder;

@Builder
public record UserBehaviorVO(
        @JsonSerialize(using = ToStringSerializer.class) Long behaviorId,
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String username,
        String nickname,
        String behaviorType,
        String targetType,
        @JsonSerialize(using = ToStringSerializer.class) Long targetId,
        String traceId,
        String extraJson,
        String createdAt) {
}
