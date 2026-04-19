package com.drinkindev.moviedataanalysis.module.movie.entity;

import lombok.Data;

@Data
public class MovieCreditProjection {

    private Long personId;

    private String personName;

    private String relationType;

    private String avatarUrl;

    private Integer sortNo;
}
