package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.math.BigDecimal;
import lombok.Builder;

@Builder
public record MovieAdminVO(
        @JsonSerialize(using = ToStringSerializer.class)
        Long movieId,
        String title,
        Integer releaseYear,
        String status,
        BigDecimal avgScore,
        String updatedAt) {
}

