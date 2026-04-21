package com.drinkindev.moviedataanalysis.module.recommendation.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.recommendation.dto.RecommendationFeedbackRequest;
import com.drinkindev.moviedataanalysis.module.recommendation.service.RecommendationService;
import com.drinkindev.moviedataanalysis.module.recommendation.vo.PlaylistCardVO;
import com.drinkindev.moviedataanalysis.module.recommendation.vo.RecommendationItemVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/hot")
    public ApiResponse<List<RecommendationItemVO>> listHotRecommendations(
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(recommendationService.listHotRecommendations(scene, limit));
    }

    @GetMapping("/personalized")
    public ApiResponse<List<RecommendationItemVO>> listPersonalizedRecommendations(
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(recommendationService.listPersonalizedRecommendations(limit));
    }

    @GetMapping("/movies/{movieId}/similar")
    public ApiResponse<List<RecommendationItemVO>> listSimilarMovies(
            @PathVariable Long movieId,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(recommendationService.listSimilarMovies(movieId, limit));
    }

    @GetMapping("/playlists/featured")
    public ApiResponse<List<PlaylistCardVO>> listFeaturedPlaylists(
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(recommendationService.listFeaturedPlaylists(scene, limit));
    }

    @PostMapping("/feedback")
    public ApiResponse<Void> submitFeedback(@Valid @RequestBody RecommendationFeedbackRequest request) {
        recommendationService.submitFeedback(request);
        return ApiResponse.success();
    }
}
