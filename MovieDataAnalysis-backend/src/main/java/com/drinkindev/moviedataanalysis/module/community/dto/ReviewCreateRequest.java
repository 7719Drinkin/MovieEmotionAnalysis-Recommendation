package com.drinkindev.moviedataanalysis.module.community.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ReviewCreateRequest(
        @NotBlank @Size(max = 1000) String content,
        @Size(max = 9) List<@Size(max = 512) String> imageUrls,
        @DecimalMin("1.0") @DecimalMax("10.0") BigDecimal score
) {
}
