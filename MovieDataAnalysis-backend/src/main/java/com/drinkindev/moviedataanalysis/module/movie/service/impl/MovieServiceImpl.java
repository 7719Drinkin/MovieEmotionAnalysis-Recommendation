package com.drinkindev.moviedataanalysis.module.movie.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.movie.dto.MoviePageQuery;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieCardProjection;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieCreditProjection;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieDetailProjection;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieEntity;
import com.drinkindev.moviedataanalysis.module.movie.mapper.MovieMapper;
import com.drinkindev.moviedataanalysis.module.movie.service.MovieService;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCardVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCreditVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieDetailVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieMediaVO;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MovieServiceImpl implements MovieService {

    private static final String DEFAULT_SORT_BY = "updatedAt";
    private static final String DEFAULT_SORT_DIRECTION = "DESC";
    private static final String STATUS_ONLINE = "ONLINE";
    private static final String BEHAVIOR_VIEW_MOVIE = "VIEW_MOVIE";
    private static final String TARGET_MOVIE = "MOVIE";

    private final MovieMapper movieMapper;
    private final CacheClient cacheClient;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MovieCardVO> pageMovies(MoviePageQuery query) {
        PageRequest pageRequest = PageRequest.of(query.pageNo(), query.pageSize());
        String sortBy = normalizeSortBy(query.sortBy());
        String sortDirection = normalizeSortDirection(query.sortDirection());
        long total = movieMapper.countPage(
                query.keyword(),
                normalizeGenreIds(query.genreIds()),
                query.yearStart(),
                query.yearEnd(),
                query.scoreMin(),
                query.scoreMax());
        List<MovieCardVO> records = movieMapper.selectPage(
                        query.keyword(),
                        normalizeGenreIds(query.genreIds()),
                        query.yearStart(),
                        query.yearEnd(),
                        query.scoreMin(),
                        query.scoreMax(),
                        sortBy,
                        sortDirection,
                        pageRequest.offset(),
                        pageRequest.pageSize())
                .stream()
                .map(this::toCardVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public MovieDetailVO getMovieDetail(Long movieId) {
        Long currentUserId = currentUserContext.currentUserId().orElse(null);
        String cacheKey = RedisKeys.movieDetail(movieId);
        if (currentUserId == null) {
            MovieDetailVO cached = cacheClient.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }

        MovieDetailProjection projection = movieMapper.selectDetailById(movieId);
        if (projection == null) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        MovieDetailVO detail = toDetailVO(
                projection,
                listCreditVOs(movieId),
                currentUserId != null && movieMapper.countUserFavorite(currentUserId, movieId) > 0,
                currentUserId != null && movieMapper.countUserActiveRating(currentUserId, movieId) > 0);
        if (currentUserId == null) {
            cacheClient.put(cacheKey, detail, CacheTtlConstants.MOVIE_DETAIL);
        }
        return detail;
    }

    @Override
    @Transactional
    public void recordMovieView(Long movieId) {
        requireOnlineMovie(movieId);
        Long currentUserId = currentUserContext.currentUserId().orElse(null);
        movieMapper.insertBehaviorLog(
                idGenerator.nextId(),
                currentUserId,
                BEHAVIOR_VIEW_MOVIE,
                TARGET_MOVIE,
                movieId,
                TraceIdContext.getTraceId(),
                "{\"source\":\"movie_detail\"}");
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovieCreditVO> getMovieCredits(Long movieId) {
        requireOnlineMovie(movieId);
        String cacheKey = RedisKeys.movieCredits(movieId);

        @SuppressWarnings("unchecked")
        List<MovieCreditVO> cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        List<MovieCreditVO> credits = listCreditVOs(movieId);
        cacheClient.put(cacheKey, credits, CacheTtlConstants.MOVIE_CREDITS);
        return credits;
    }

    @Override
    @Transactional(readOnly = true)
    public MovieMediaVO getMovieMedia(Long movieId) {
        MovieEntity movie = requireOnlineMovie(movieId);
        String cacheKey = RedisKeys.movieMedia(movieId);
        MovieMediaVO cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        MovieMediaVO media = MovieMediaVO.builder()
                .posterUrl(movie.getPosterUrl())
                .galleryUrls(movieMapper.selectGalleryUrlsByMovieId(movieId))
                .build();
        cacheClient.put(cacheKey, media, CacheTtlConstants.MOVIE_MEDIA);
        return media;
    }

    private MovieCardVO toCardVO(MovieCardProjection projection) {
        return MovieCardVO.builder()
                .movieId(projection.getMovieId())
                .title(projection.getTitle())
                .posterUrl(projection.getPosterUrl())
                .releaseYear(projection.getReleaseYear())
                .avgScore(defaultScore(projection.getAvgScore()))
                .genreNames(splitNames(projection.getGenreNames()))
                .summary(projection.getSummary())
                .build();
    }

    private MovieDetailVO toDetailVO(
            MovieDetailProjection projection,
            List<MovieCreditVO> credits,
            boolean userFavorite,
            boolean userRated) {
        return MovieDetailVO.builder()
                .movieId(projection.getMovieId())
                .title(projection.getTitle())
                .originalTitle(projection.getOriginalTitle())
                .summary(projection.getSummary())
                .posterUrl(projection.getPosterUrl())
                .releaseDate(projection.getReleaseDate())
                .runtimeMinutes(projection.getRuntimeMinutes())
                .language(projection.getLanguage())
                .region(projection.getRegion())
                .avgScore(defaultScore(projection.getAvgScore()))
                .scoreCount(projection.getScoreCount() == null ? 0 : projection.getScoreCount())
                .genreNames(splitNames(projection.getGenreNames()))
                .tagNames(splitNames(projection.getTagNames()))
                .credits(credits)
                .userFavorite(userFavorite)
                .userRated(userRated)
                .build();
    }

    private List<MovieCreditVO> listCreditVOs(Long movieId) {
        return movieMapper.selectCreditsByMovieId(movieId).stream()
                .map(this::toCreditVO)
                .toList();
    }

    private MovieCreditVO toCreditVO(MovieCreditProjection projection) {
        return MovieCreditVO.builder()
                .personId(projection.getPersonId())
                .personName(projection.getPersonName())
                .relationType(projection.getRelationType())
                .avatarUrl(projection.getAvatarUrl())
                .sortNo(projection.getSortNo())
                .build();
    }

    private MovieEntity requireOnlineMovie(Long movieId) {
        MovieEntity movie = movieMapper.selectById(movieId);
        if (movie == null || !STATUS_ONLINE.equals(movie.getStatus())) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        return movie;
    }

    private List<Long> normalizeGenreIds(List<Long> genreIds) {
        if (genreIds == null) {
            return Collections.emptyList();
        }
        return genreIds.stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
    }

    private String normalizeSortBy(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return DEFAULT_SORT_BY;
        }
        return switch (sortBy) {
            case "releaseYear", "avgScore", "scoreCount", "title", "updatedAt" -> sortBy;
            default -> DEFAULT_SORT_BY;
        };
    }

    private String normalizeSortDirection(String sortDirection) {
        return "ASC".equalsIgnoreCase(sortDirection) ? "ASC" : DEFAULT_SORT_DIRECTION;
    }

    private BigDecimal defaultScore(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private List<String> splitNames(String names) {
        if (names == null || names.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(names.split(","))
                .map(String::trim)
                .filter(name -> !name.isBlank())
                .distinct()
                .toList();
    }
}
