package com.drinkindev.moviedataanalysis.module.community.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.community.dto.RatingUpsertRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewPageQuery;
import com.drinkindev.moviedataanalysis.module.community.service.ReviewService;
import com.drinkindev.moviedataanalysis.module.community.vo.RatingVO;
import com.drinkindev.moviedataanalysis.module.community.vo.ReviewVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/movies/{movieId}/ratings")
    public ApiResponse<RatingVO> upsertRating(
            @PathVariable Long movieId,
            @Valid @RequestBody RatingUpsertRequest request) {
        return ApiResponse.success(reviewService.upsertRating(movieId, request));
    }

    @GetMapping("/movies/{movieId}/reviews")
    public ApiResponse<PageResponse<ReviewVO>> pageMovieReviews(
            @PathVariable Long movieId,
            @RequestParam(required = false) String sortType,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(reviewService.pageMovieReviews(
                new ReviewPageQuery(movieId, sortType, pageNo, pageSize)));
    }

    @PostMapping("/movies/{movieId}/reviews")
    public ApiResponse<IdVO> createReview(
            @PathVariable Long movieId,
            @Valid @RequestBody ReviewCreateRequest request) {
        return ApiResponse.success(reviewService.createReview(movieId, request));
    }

    @GetMapping("/reviews/hot")
    public ApiResponse<List<ReviewVO>> listHotReviews(
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(reviewService.listHotReviews(movieId, limit));
    }

    @PostMapping("/reviews/{reviewId}/likes")
    public ApiResponse<Void> likeReview(@PathVariable Long reviewId) {
        reviewService.likeReview(reviewId);
        return ApiResponse.success();
    }

    @DeleteMapping("/reviews/{reviewId}/likes")
    public ApiResponse<Void> unlikeReview(@PathVariable Long reviewId) {
        reviewService.unlikeReview(reviewId);
        return ApiResponse.success();
    }
}
