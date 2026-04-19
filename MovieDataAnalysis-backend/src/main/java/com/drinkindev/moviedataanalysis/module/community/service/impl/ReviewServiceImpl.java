package com.drinkindev.moviedataanalysis.module.community.service.impl;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewPageQuery;
import com.drinkindev.moviedataanalysis.module.community.entity.ReviewProjection;
import com.drinkindev.moviedataanalysis.module.community.mapper.ReviewMapper;
import com.drinkindev.moviedataanalysis.module.community.service.ReviewService;
import com.drinkindev.moviedataanalysis.module.community.vo.ReviewVO;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final long DEFAULT_PAGE_NO = 1L;
    private static final long DEFAULT_PAGE_SIZE = 10L;
    private static final long MAX_PAGE_SIZE = 50L;
    private static final int DEFAULT_HOT_LIMIT = 10;
    private static final int MAX_HOT_LIMIT = 50;
    private static final String SORT_HOT = "HOT";
    private static final String SORT_LATEST = "LATEST";

    private final ReviewMapper reviewMapper;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewVO> pageMovieReviews(ReviewPageQuery query) {
        long pageNo = normalizePageNo(query == null ? null : query.pageNo());
        long pageSize = normalizePageSize(query == null ? null : query.pageSize());
        Long movieId = query == null ? null : query.movieId();
        String sortType = normalizeSortType(query == null ? null : query.sortType());
        String cacheKey = RedisKeys.movieReviews(movieId, sortType, pageNo, pageSize);
        PageResponse<ReviewVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        long total = reviewMapper.countApprovedByMovieId(movieId);
        List<ReviewVO> records = reviewMapper
                .selectApprovedByMovieId(movieId, sortType, (pageNo - 1) * pageSize, pageSize)
                .stream()
                .map(this::toVO)
                .toList();
        PageResponse<ReviewVO> page = PageResponse.of(pageNo, pageSize, total, records);
        cacheClient.put(cacheKey, page, CacheTtlConstants.REVIEW);
        return page;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewVO> listHotReviews(Long movieId, Integer limit) {
        int normalizedLimit = normalizeLimit(limit);
        String scope = movieId == null ? "all" : "movie-" + movieId;
        String cacheKey = RedisKeys.hotReviews(scope, normalizedLimit);
        List<ReviewVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        List<ReviewVO> reviews = reviewMapper.selectHotReviews(movieId, normalizedLimit)
                .stream()
                .map(this::toVO)
                .toList();
        cacheClient.put(cacheKey, reviews, CacheTtlConstants.REVIEW);
        return reviews;
    }

    private ReviewVO toVO(ReviewProjection projection) {
        return ReviewVO.builder()
                .reviewId(projection.getReviewId())
                .movieId(projection.getMovieId())
                .movieTitle(projection.getMovieTitle())
                .userId(projection.getUserId())
                .nickname(projection.getNickname())
                .avatarUrl(projection.getAvatarUrl())
                .content(projection.getContent())
                .imageUrls(splitImageUrls(projection.getImageUrlsCsv()))
                .score(projection.getScore())
                .sentimentLabel(projection.getSentimentLabel())
                .likeCount(projection.getLikeCount() == null ? 0 : projection.getLikeCount())
                .likedByCurrentUser(false)
                .createdAt(projection.getCreatedAt())
                .build();
    }

    private List<String> splitImageUrls(String imageUrlsCsv) {
        if (imageUrlsCsv == null || imageUrlsCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(imageUrlsCsv.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }

    private String normalizeSortType(String sortType) {
        if (sortType == null || sortType.isBlank()) {
            return SORT_LATEST;
        }
        return SORT_HOT.equalsIgnoreCase(sortType) ? SORT_HOT : SORT_LATEST;
    }

    private long normalizePageNo(Long pageNo) {
        return pageNo == null || pageNo < 1 ? DEFAULT_PAGE_NO : pageNo;
    }

    private long normalizePageSize(Long pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return DEFAULT_HOT_LIMIT;
        }
        return Math.min(limit, MAX_HOT_LIMIT);
    }
}
