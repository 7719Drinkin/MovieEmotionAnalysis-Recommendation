package com.drinkindev.moviedataanalysis.module.community.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record TopicCreateRequest(
        @NotBlank @Size(min = 2, max = 120) String title,
        @NotBlank @Size(min = 5, max = 5000) String content,
        @Size(max = 9) List<@Size(max = 512) String> imageUrls) {
}
