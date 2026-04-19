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
public class GenreVO {

    private Long genreId;

    private String name;

    private Long parentId;

    private Integer sortNo;
}
