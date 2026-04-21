package com.drinkindev.moviedataanalysis.module.recommendation.dto;

import jakarta.validation.constraints.Size;

public record RecommendationFeedbackRequest(
        Long recommendationId,
        @Size(max = 32) String feedbackType,
        Long targetMovieId) {
}
