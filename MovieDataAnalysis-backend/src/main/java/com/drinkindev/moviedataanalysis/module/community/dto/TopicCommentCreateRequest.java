package com.drinkindev.moviedataanalysis.module.community.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TopicCommentCreateRequest(
        Long parentCommentId,
        @NotBlank @Size(min = 1, max = 1000) String content) {
}
