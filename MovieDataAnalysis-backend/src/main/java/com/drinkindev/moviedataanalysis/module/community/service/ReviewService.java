package com.drinkindev.moviedataanalysis.module.community.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewPageQuery;
import com.drinkindev.moviedataanalysis.module.community.vo.ReviewVO;
import java.util.List;

public interface ReviewService {

    PageResponse<ReviewVO> pageMovieReviews(ReviewPageQuery query);

    List<ReviewVO> listHotReviews(Long movieId, Integer limit);
}
