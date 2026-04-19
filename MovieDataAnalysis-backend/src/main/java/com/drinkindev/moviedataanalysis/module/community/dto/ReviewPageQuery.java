package com.drinkindev.moviedataanalysis.module.community.dto;

public record ReviewPageQuery(
        Long movieId,
        String sortType,
        Long pageNo,
        Long pageSize
) {
}
