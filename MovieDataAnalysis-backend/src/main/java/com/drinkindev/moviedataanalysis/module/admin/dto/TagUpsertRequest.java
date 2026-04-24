package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TagUpsertRequest(
        @NotBlank @Size(max = 128) String name,
        @NotBlank @Size(max = 32) String tagType) {
}

