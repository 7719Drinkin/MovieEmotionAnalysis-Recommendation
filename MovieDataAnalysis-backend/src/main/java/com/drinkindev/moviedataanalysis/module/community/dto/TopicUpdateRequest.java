package com.drinkindev.moviedataanalysis.module.community.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TopicUpdateRequest(
        @NotBlank @Size(min = 2, max = 120) String title,
        @NotBlank @Size(min = 5, max = 5000) String content) {
}
