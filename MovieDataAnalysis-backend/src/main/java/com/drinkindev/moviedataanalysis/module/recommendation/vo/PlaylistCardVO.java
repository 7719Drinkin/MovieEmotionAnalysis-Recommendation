package com.drinkindev.moviedataanalysis.module.recommendation.vo;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PlaylistCardVO {

    private Long playlistId;

    private String title;

    private String coverUrl;

    private String reason;
}
