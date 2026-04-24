package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MovieAdminProjection {

    private Long movieId;

    private String title;

    private Integer releaseYear;

    private String status;

    private BigDecimal avgScore;

    private String updatedAt;
}

