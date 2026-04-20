package com.drinkindev.moviedataanalysis.module.community.service;

import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.community.dto.RatingUpsertRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewPageQuery;
import com.drinkindev.moviedataanalysis.module.community.vo.RatingVO;
import com.drinkindev.moviedataanalysis.module.community.vo.ReviewVO;
import java.util.List;

public interface ReviewService {

    RatingVO upsertRating(Long movieId, RatingUpsertRequest request);

    PageResponse<ReviewVO> pageMovieReviews(ReviewPageQuery query);

    IdVO createReview(Long movieId, ReviewCreateRequest request);

    List<ReviewVO> listHotReviews(Long movieId, Integer limit);

    void likeReview(Long reviewId);

    void unlikeReview(Long reviewId);
}
