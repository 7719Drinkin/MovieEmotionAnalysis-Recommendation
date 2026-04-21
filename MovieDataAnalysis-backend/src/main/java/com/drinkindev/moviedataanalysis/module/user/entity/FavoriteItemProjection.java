package com.drinkindev.moviedataanalysis.module.user.entity;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FavoriteItemProjection {

    private Long favoriteId;

    private String targetType;

    private Long targetId;

    private String title;

    private String coverUrl;

    private LocalDateTime createdAt;
}
