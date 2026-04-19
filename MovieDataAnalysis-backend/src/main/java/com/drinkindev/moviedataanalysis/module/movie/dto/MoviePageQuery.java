package com.drinkindev.moviedataanalysis.module.movie.dto;

import java.math.BigDecimal;
import java.util.List;

public record MoviePageQuery(
        String keyword,
        List<Long> genreIds,
        Integer yearStart,
        Integer yearEnd,
        BigDecimal scoreMin,
        BigDecimal scoreMax,
        String sortBy,
        String sortDirection,
        Long pageNo,
        Long pageSize
) {
}
