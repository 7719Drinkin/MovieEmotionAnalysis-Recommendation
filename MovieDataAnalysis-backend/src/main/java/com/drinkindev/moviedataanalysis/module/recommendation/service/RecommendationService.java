package com.drinkindev.moviedataanalysis.module.recommendation.service;

import com.drinkindev.moviedataanalysis.module.recommendation.dto.RecommendationFeedbackRequest;
import com.drinkindev.moviedataanalysis.module.recommendation.vo.PlaylistCardVO;
import com.drinkindev.moviedataanalysis.module.recommendation.vo.RecommendationItemVO;
import java.util.List;

public interface RecommendationService {

    List<RecommendationItemVO> listHotRecommendations(String scene, Integer limit);

    List<RecommendationItemVO> listPersonalizedRecommendations(Integer limit);

    List<RecommendationItemVO> listSimilarMovies(Long movieId, Integer limit);

    List<PlaylistCardVO> listFeaturedPlaylists(String scene, Integer limit);

    void submitFeedback(RecommendationFeedbackRequest request);
}
