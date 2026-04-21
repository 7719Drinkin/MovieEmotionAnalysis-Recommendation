package com.drinkindev.moviedataanalysis.module.user.vo;

import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record FavoriteItemVO(
        Long favoriteId,
        String targetType,
        Long targetId,
        String title,
        String coverUrl,
        LocalDateTime createdAt
) {
}
