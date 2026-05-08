package com.drinkindev.moviedataanalysis.module.community.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.config.properties.FileStorageProperties;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.auth.service.CurrentUserService;
import com.drinkindev.moviedataanalysis.module.community.dto.RatingUpsertRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewCreateRequest;
import com.drinkindev.moviedataanalysis.module.community.dto.ReviewPageQuery;
import com.drinkindev.moviedataanalysis.module.community.entity.RatingProjection;
import com.drinkindev.moviedataanalysis.module.community.entity.ReviewMediaInsertRow;
import com.drinkindev.moviedataanalysis.module.community.entity.ReviewProjection;
import com.drinkindev.moviedataanalysis.module.community.mapper.ReviewMapper;
import com.drinkindev.moviedataanalysis.module.community.service.ReviewService;
import com.drinkindev.moviedataanalysis.module.community.vo.RatingVO;
import com.drinkindev.moviedataanalysis.module.community.vo.ReviewVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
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
    private static final String REVIEW_STATUS_PENDING = "PENDING";
    private static final String BEHAVIOR_RATE_MOVIE = "RATE_MOVIE";
    private static final String BEHAVIOR_CREATE_REVIEW = "CREATE_REVIEW";
    private static final String BEHAVIOR_LIKE_REVIEW = "LIKE_REVIEW";
    private static final String BEHAVIOR_UNLIKE_REVIEW = "UNLIKE_REVIEW";
    private static final String TARGET_MOVIE = "MOVIE";
    private static final String TARGET_REVIEW = "REVIEW";
    private static final int MAX_REVIEW_IMAGE_COUNT = 9;

    private final ReviewMapper reviewMapper;
    private final CacheClient cacheClient;
    private final IdGenerator idGenerator;
    private final CurrentUserService currentUserService;
    private final FileStorageProperties fileStorageProperties;

    @Override
    @Transactional
    public RatingVO upsertRating(Long movieId, RatingUpsertRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        requireOnlineMovie(movieId);
        BigDecimal score = normalizeScore(request == null ? null : request.score());
        RatingVO rating = upsertRatingInternal(movieId, userId, score);
        insertBehaviorLog(userId, BEHAVIOR_RATE_MOVIE, TARGET_MOVIE, movieId, "{\"score\":" + score + "}");
        evictRatingCaches(movieId, userId);
        return rating;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewVO> pageMovieReviews(ReviewPageQuery query) {
        long pageNo = normalizePageNo(query == null ? null : query.pageNo());
        long pageSize = normalizePageSize(query == null ? null : query.pageSize());
        Long movieId = query == null ? null : query.movieId();
        String sortType = normalizeSortType(query == null ? null : query.sortType());
        Long currentUserId = currentUserService.currentUserIdOrNull();
        String cacheKey = RedisKeys.movieReviews(movieId, sortType, pageNo, pageSize);
        if (currentUserId == null) {
            PageResponse<ReviewVO> cached = cacheClient.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }

        long total = reviewMapper.countApprovedByMovieId(movieId);
        List<ReviewVO> records = reviewMapper
                .selectApprovedByMovieId(movieId, sortType, currentUserId, (pageNo - 1) * pageSize, pageSize)
                .stream()
                .map(this::toVO)
                .toList();
        PageResponse<ReviewVO> page = PageResponse.of(pageNo, pageSize, total, records);
        if (currentUserId == null) {
            cacheClient.put(cacheKey, page, CacheTtlConstants.REVIEW);
        }
        return page;
    }

    @Override
    @Transactional
    public IdVO createReview(Long movieId, ReviewCreateRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        requireOnlineMovie(movieId);
        String content = normalizeContent(request == null ? null : request.content());
        BigDecimal score = request == null || request.score() == null ? null : normalizeScore(request.score());
        Long reviewId = idGenerator.nextId();

        reviewMapper.insertReview(reviewId, movieId, userId, score, content, REVIEW_STATUS_PENDING);
        List<ReviewMediaInsertRow> mediaRows = mediaRows(reviewId, request == null ? null : request.imageUrls());
        if (!mediaRows.isEmpty()) {
            reviewMapper.insertReviewMedia(mediaRows);
        }
        if (score != null) {
            upsertRatingInternal(movieId, userId, score);
        }
        insertBehaviorLog(userId, BEHAVIOR_CREATE_REVIEW, TARGET_MOVIE, movieId, "{\"reviewId\":" + reviewId + "}");
        evictReviewCaches(movieId);
        if (score != null) {
            evictRatingCaches(movieId, userId);
        }
        return new IdVO(reviewId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewVO> listHotReviews(Long movieId, Integer limit) {
        int normalizedLimit = normalizeLimit(limit);
        String scope = movieId == null ? "all" : "movie-" + movieId;
        Long currentUserId = currentUserService.currentUserIdOrNull();
        String cacheKey = RedisKeys.hotReviews(scope, normalizedLimit);
        if (currentUserId == null) {
            List<ReviewVO> cached = cacheClient.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }

        List<ReviewVO> reviews = reviewMapper.selectHotReviews(movieId, currentUserId, normalizedLimit)
                .stream()
                .map(this::toVO)
                .toList();
        if (currentUserId == null) {
            cacheClient.put(cacheKey, reviews, CacheTtlConstants.REVIEW);
        }
        return reviews;
    }

    @Override
    @Transactional
    public void likeReview(Long reviewId) {
        Long userId = currentUserService.requireCurrentUserId();
        Long movieId = requireApprovedReview(reviewId);
        int inserted = reviewMapper.insertReviewLike(idGenerator.nextId(), reviewId, userId);
        if (inserted > 0) {
            reviewMapper.incrementReviewLikeCount(reviewId);
            insertBehaviorLog(userId, BEHAVIOR_LIKE_REVIEW, TARGET_REVIEW, reviewId, null);
            evictReviewCaches(movieId);
        }
    }

    @Override
    @Transactional
    public void unlikeReview(Long reviewId) {
        Long userId = currentUserService.requireCurrentUserId();
        Long movieId = requireApprovedReview(reviewId);
        int deleted = reviewMapper.deleteReviewLike(reviewId, userId);
        if (deleted > 0) {
            reviewMapper.decrementReviewLikeCount(reviewId);
            insertBehaviorLog(userId, BEHAVIOR_UNLIKE_REVIEW, TARGET_REVIEW, reviewId, null);
            evictReviewCaches(movieId);
        }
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
                .likedByCurrentUser(Boolean.TRUE.equals(projection.getLikedByCurrentUser()))
                .createdAt(projection.getCreatedAt())
                .build();
    }

    private RatingVO toRatingVO(RatingProjection projection) {
        return RatingVO.builder()
                .ratingId(projection.getRatingId())
                .movieId(projection.getMovieId())
                .userId(projection.getUserId())
                .score(projection.getScore())
                .createdAt(projection.getCreatedAt())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private RatingVO upsertRatingInternal(Long movieId, Long userId, BigDecimal score) {
        reviewMapper.upsertRating(idGenerator.nextId(), movieId, userId, score);
        reviewMapper.ensureRatingSummary(movieId);
        reviewMapper.refreshRatingSummary(movieId);
        RatingProjection rating = reviewMapper.selectActiveRating(movieId, userId);
        if (rating == null) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "评分写入失败");
        }
        return toRatingVO(rating);
    }

    private void requireOnlineMovie(Long movieId) {
        if (movieId == null || reviewMapper.countOnlineMovie(movieId) == 0) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
    }

    private Long requireApprovedReview(Long reviewId) {
        if (reviewId == null) {
            throw new BusinessException(ErrorCode.REVIEW_001);
        }
        Long movieId = reviewMapper.selectApprovedReviewMovieId(reviewId);
        if (movieId == null) {
            throw new BusinessException(ErrorCode.REVIEW_001);
        }
        return movieId;
    }

    private BigDecimal normalizeScore(BigDecimal score) {
        if (score == null) {
            throw new BusinessException(ErrorCode.COMMON_001, "score 不能为空");
        }
        if (score.compareTo(BigDecimal.ONE) < 0 || score.compareTo(BigDecimal.TEN) > 0) {
            throw new BusinessException(ErrorCode.COMMON_001, "score 必须在 1 到 10 之间");
        }
        return score.setScale(1, RoundingMode.HALF_UP);
    }

    private String normalizeContent(String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, "content 不能为空");
        }
        String normalized = content.trim();
        if (normalized.length() > 1000) {
            throw new BusinessException(ErrorCode.COMMON_001, "content 长度不能超过 1000");
        }
        return normalized;
    }

    private List<ReviewMediaInsertRow> mediaRows(Long reviewId, List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return List.of();
        }
        List<String> normalizedUrls = imageUrls.stream()
                .map(this::normalizeReviewImageUrl)
                .filter(url -> !url.isBlank())
                .distinct()
                .toList();
        if (normalizedUrls.size() > MAX_REVIEW_IMAGE_COUNT) {
            throw new BusinessException(ErrorCode.COMMON_001, "评论图片数量不能超过 9 张");
        }
        return IntStream.range(0, normalizedUrls.size())
                .mapToObj(index -> new ReviewMediaInsertRow(
                        idGenerator.nextId(),
                        reviewId,
                        normalizedUrls.get(index),
                        index + 1))
                .toList();
    }

    private String normalizeReviewImageUrl(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        String normalized = url.trim();
        if (normalized.length() > 512) {
            throw new BusinessException(ErrorCode.COMMON_001, "评论图片 URL 长度不能超过 512");
        }
        if (!normalized.startsWith(trustedImagePrefix())) {
            throw new BusinessException(ErrorCode.COMMON_001, "评论图片必须来自系统上传接口");
        }
        return normalized;
    }

    private String trustedImagePrefix() {
        String prefix = fileStorageProperties.getPublicUrlPrefix();
        if (prefix == null || prefix.isBlank()) {
            prefix = "/api/v1/files";
        }
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        return prefix + "/images/";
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

    private void insertBehaviorLog(
            Long userId,
            String behaviorType,
            String targetType,
            Long targetId,
            String extraJson) {
        reviewMapper.insertBehaviorLog(
                idGenerator.nextId(),
                userId,
                behaviorType,
                targetType,
                targetId,
                TraceIdContext.getTraceId(),
                extraJson);
    }

    private void evictReviewCaches(Long movieId) {
        cacheClient.deleteAll(cacheClient.keys("movie:reviews:" + movieId + ":*"));
        cacheClient.deleteAll(cacheClient.keys("review:hot:*"));
        cacheClient.deleteAll(cacheClient.keys("analytics:overview:*"));
        cacheClient.deleteAll(cacheClient.keys("analytics:sentiment:*"));
        cacheClient.deleteAll(cacheClient.keys("movie:rank:*"));
    }

    private void evictRatingCaches(Long movieId, Long userId) {
        cacheClient.delete(RedisKeys.movieDetail(movieId));
        cacheClient.deleteAll(cacheClient.keys("movie:search:*"));
        cacheClient.deleteAll(cacheClient.keys("movie:rank:*"));
        cacheClient.delete(RedisKeys.recommendationForUser(userId));
        cacheClient.deleteAll(cacheClient.keys(RedisKeys.recommendationForUser(userId) + ":*"));
        cacheClient.deleteAll(cacheClient.keys("rec:hot:*"));
        cacheClient.deleteAll(cacheClient.keys("rec:similar:*"));
        cacheClient.deleteAll(cacheClient.keys("analytics:overview:*"));
        cacheClient.deleteAll(cacheClient.keys("analytics:genre-distribution:*"));
    }
}
