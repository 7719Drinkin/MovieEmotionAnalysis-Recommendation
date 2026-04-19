package com.drinkindev.moviedataanalysis.module.community.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewPageQuery;
import com.drinkindev.moviedataanalysis.module.community.service.ReviewService;
import com.drinkindev.moviedataanalysis.module.community.vo.ReviewVO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/movies/{movieId}/reviews")
    public ApiResponse<PageResponse<ReviewVO>> pageMovieReviews(
            @PathVariable Long movieId,
            @RequestParam(required = false) String sortType,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(reviewService.pageMovieReviews(
                new ReviewPageQuery(movieId, sortType, pageNo, pageSize)));
    }

    @GetMapping("/reviews/hot")
    public ApiResponse<List<ReviewVO>> listHotReviews(
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(reviewService.listHotReviews(movieId, limit));
    }
}
