package com.drinkindev.moviedataanalysis.module.movie.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class GenreEntity {

    private Long id;

    private String name;

    private Long parentId;

    private String status;

    private Integer sortNo;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
