package com.drinkindev.moviedataanalysis.module.admin.entity;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TagEntity {

    private Long id;

    private String name;

    private String tagType;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

