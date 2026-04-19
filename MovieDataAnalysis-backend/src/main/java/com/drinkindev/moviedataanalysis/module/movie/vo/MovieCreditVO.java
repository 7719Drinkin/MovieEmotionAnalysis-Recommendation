package com.drinkindev.moviedataanalysis.module.movie.vo;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MovieCreditVO {

    private Long personId;

    private String personName;

    private String relationType;

    private String avatarUrl;

    private Integer sortNo;
}
