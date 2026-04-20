package com.drinkindev.moviedataanalysis.module.community.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record RatingUpsertRequest(
        @NotNull @DecimalMin("1.0") @DecimalMax("10.0") BigDecimal score
) {
}
