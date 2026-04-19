package com.drinkindev.moviedataanalysis.module.movie.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.CacheTtlConstants;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.movie.dto.MoviePageQuery;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieCardProjection;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieDetailProjection;
import com.drinkindev.moviedataanalysis.module.movie.mapper.MovieMapper;
import com.drinkindev.moviedataanalysis.module.movie.service.MovieService;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieCardVO;
import com.drinkindev.moviedataanalysis.module.movie.vo.MovieDetailVO;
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

    private final MovieMapper movieMapper;
    private final CacheClient cacheClient;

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
        String cacheKey = RedisKeys.movieDetail(movieId);
        MovieDetailVO cached = cacheClient.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        MovieDetailProjection projection = movieMapper.selectDetailById(movieId);
        if (projection == null) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        MovieDetailVO detail = toDetailVO(projection);
        cacheClient.put(cacheKey, detail, CacheTtlConstants.MOVIE_DETAIL);
        return detail;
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

    private MovieDetailVO toDetailVO(MovieDetailProjection projection) {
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
                .credits(Collections.emptyList())
                .userFavorite(false)
                .userRated(false)
                .build();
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
