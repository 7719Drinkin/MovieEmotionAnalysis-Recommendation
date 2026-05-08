package com.drinkindev.moviedataanalysis.module.admin.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.page.PageRequest;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.infra.cache.CacheClient;
import com.drinkindev.moviedataanalysis.infra.cache.RedisKeys;
import com.drinkindev.moviedataanalysis.module.admin.dto.MovieAdminUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.entity.MovieAdminDetailProjection;
import com.drinkindev.moviedataanalysis.module.admin.entity.MovieAdminProjection;
import com.drinkindev.moviedataanalysis.module.admin.mapper.MovieAdminMapper;
import com.drinkindev.moviedataanalysis.module.admin.service.MovieAdminService;
import com.drinkindev.moviedataanalysis.module.admin.vo.MovieAdminDetailVO;
import com.drinkindev.moviedataanalysis.module.admin.vo.MovieAdminVO;
import com.drinkindev.moviedataanalysis.module.auth.support.AuthenticatedUser;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.movie.entity.MovieEntity;
import com.drinkindev.moviedataanalysis.module.movie.mapper.MovieMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MovieAdminServiceImpl implements MovieAdminService {

    private static final Set<String> QUERY_STATUSES = Set.of("ONLINE", "OFFLINE", "DELETED");
    private static final Set<String> EDITABLE_STATUSES = Set.of("ONLINE", "OFFLINE");
    private static final String STATUS_ONLINE = "ONLINE";
    private static final String STATUS_OFFLINE = "OFFLINE";
    private static final String STATUS_DELETED = "DELETED";
    private static final String RELATION_DIRECTOR = "DIRECTOR";
    private static final String RELATION_STARRING = "STARRING";
    private static final String TARGET_MOVIE = "MOVIE";
    private static final String ROLE_ADMIN = "ADMIN";

    private final MovieAdminMapper movieAdminMapper;
    private final MovieMapper movieMapper;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;
    private final CacheClient cacheClient;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MovieAdminVO> pageMovies(
            String keyword,
            String status,
            Long pageNo,
            Long pageSize) {
        PageRequest pageRequest = PageRequest.of(pageNo, pageSize);
        String normalizedKeyword = normalizeOptional(keyword);
        String normalizedStatus = normalizeQueryStatus(status);
        long total = movieAdminMapper.countMovies(normalizedKeyword, normalizedStatus);
        List<MovieAdminVO> records = movieAdminMapper
                .selectMovies(normalizedKeyword, normalizedStatus, pageRequest.offset(), pageRequest.pageSize())
                .stream()
                .map(this::toVO)
                .toList();
        return PageResponse.of(pageRequest.pageNo(), pageRequest.pageSize(), total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public MovieAdminDetailVO getMovie(Long movieId) {
        Long normalizedMovieId = normalizeRequiredId(movieId, "movieId");
        MovieAdminDetailProjection projection = movieAdminMapper.selectMovieDetail(normalizedMovieId);
        if (projection == null) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        return MovieAdminDetailVO.builder()
                .movieId(projection.getMovieId())
                .title(projection.getTitle())
                .originalTitle(projection.getOriginalTitle())
                .summary(projection.getSummary())
                .posterUrl(projection.getPosterUrl())
                .releaseDate(projection.getReleaseDate())
                .runtimeMinutes(projection.getRuntimeMinutes())
                .language(projection.getLanguage())
                .region(projection.getRegion())
                .status(projection.getStatus())
                .directorIds(parseIdCsv(projection.getDirectorIdsCsv()))
                .actorIds(parseIdCsv(projection.getActorIdsCsv()))
                .genreIds(parseIdCsv(projection.getGenreIdsCsv()))
                .tagIds(parseIdCsv(projection.getTagIdsCsv()))
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    @Override
    @Transactional
    public IdVO createMovie(MovieAdminUpsertRequest request) {
        AuthenticatedUser operator = requireOperator();
        MoviePayload payload = normalizePayload(request, null);
        Long sourceId = movieAdminMapper.selectDefaultSourceId();
        if (sourceId == null || sourceId <= 0) {
            throw new BusinessException(ErrorCode.SOURCE_003, "缺少可用的数据源配置");
        }

        long movieId = idGenerator.nextId();
        String sourceMovieCode = "LOCAL-" + movieId;
        int inserted = movieAdminMapper.insertMovie(
                movieId,
                sourceMovieCode,
                payload.title(),
                payload.originalTitle(),
                payload.summary(),
                payload.posterUrl(),
                payload.releaseDate(),
                payload.releaseYear(),
                payload.runtimeMinutes(),
                payload.language(),
                payload.region(),
                payload.status(),
                sourceId);
        if (inserted == 0) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "新增电影失败");
        }

        syncMovieRelations(movieId, payload);
        evictMovieRelatedCaches(movieId);
        insertAuditLog(
                operator,
                "CREATE_MOVIE",
                movieId,
                Map.of(),
                movieSnapshot(requireMovie(movieId), payload));
        return new IdVO(movieId);
    }

    @Override
    @Transactional
    public void updateMovie(Long movieId, MovieAdminUpsertRequest request) {
        Long normalizedMovieId = normalizeRequiredId(movieId, "movieId");
        AuthenticatedUser operator = requireOperator();
        MovieEntity before = requireMovie(normalizedMovieId);
        if (STATUS_DELETED.equals(before.getStatus())) {
            throw new BusinessException(ErrorCode.COMMON_001, "已删除电影不允许编辑");
        }

        MoviePayload payload = normalizePayload(request, before.getStatus());
        int updated = movieAdminMapper.updateMovie(
                normalizedMovieId,
                payload.title(),
                payload.originalTitle(),
                payload.summary(),
                payload.posterUrl(),
                payload.releaseDate(),
                payload.releaseYear(),
                payload.runtimeMinutes(),
                payload.language(),
                payload.region(),
                payload.status());
        if (updated == 0) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }

        syncMovieRelations(normalizedMovieId, payload);
        evictMovieRelatedCaches(normalizedMovieId);
        insertAuditLog(
                operator,
                "UPDATE_MOVIE",
                normalizedMovieId,
                movieSnapshot(before, null),
                movieSnapshot(requireMovie(normalizedMovieId), payload));
    }

    @Override
    @Transactional
    public void publishMovie(Long movieId) {
        changeMovieStatus(movieId, STATUS_ONLINE, "PUBLISH_MOVIE");
    }

    @Override
    @Transactional
    public void offlineMovie(Long movieId) {
        changeMovieStatus(movieId, STATUS_OFFLINE, "OFFLINE_MOVIE");
    }

    @Override
    @Transactional
    public void deleteMovie(Long movieId) {
        changeMovieStatus(movieId, STATUS_DELETED, "DELETE_MOVIE");
    }

    private void changeMovieStatus(Long movieId, String targetStatus, String actionType) {
        Long normalizedMovieId = normalizeRequiredId(movieId, "movieId");
        AuthenticatedUser operator = requireOperator();
        MovieEntity before = requireMovie(normalizedMovieId);
        if (STATUS_DELETED.equals(before.getStatus()) && !STATUS_DELETED.equals(targetStatus)) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        if (targetStatus.equals(before.getStatus())) {
            return;
        }

        int updated = movieAdminMapper.updateMovieStatus(normalizedMovieId, targetStatus);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        if (STATUS_DELETED.equals(targetStatus)) {
            clearMovieRelations(normalizedMovieId);
        }
        evictMovieRelatedCaches(normalizedMovieId);
        MovieEntity after = requireMovie(normalizedMovieId);
        insertAuditLog(
                operator,
                actionType,
                normalizedMovieId,
                movieSnapshot(before, null),
                movieSnapshot(after, null));
    }

    private void syncMovieRelations(Long movieId, MoviePayload payload) {
        validatePersonIds(payload.directorIds(), "directorIds");
        validatePersonIds(payload.actorIds(), "actorIds");
        validateGenreIds(payload.genreIds());
        validateTagIds(payload.tagIds());

        clearMovieRelations(movieId);

        for (Long genreId : payload.genreIds()) {
            movieAdminMapper.insertMovieGenre(idGenerator.nextId(), movieId, genreId);
        }
        for (Long tagId : payload.tagIds()) {
            movieAdminMapper.insertMovieTag(idGenerator.nextId(), movieId, tagId, 1.0D);
        }

        int sortNo = 0;
        for (Long personId : payload.directorIds()) {
            movieAdminMapper.insertMoviePerson(idGenerator.nextId(), movieId, personId, RELATION_DIRECTOR, sortNo++);
        }
        sortNo = 0;
        for (Long personId : payload.actorIds()) {
            movieAdminMapper.insertMoviePerson(idGenerator.nextId(), movieId, personId, RELATION_STARRING, sortNo++);
        }
    }

    private void clearMovieRelations(Long movieId) {
        movieAdminMapper.deleteMovieGenres(movieId);
        movieAdminMapper.deleteMovieTags(movieId);
        movieAdminMapper.deleteMoviePeople(movieId);
    }

    private void validatePersonIds(List<Long> personIds, String fieldName) {
        if (personIds.isEmpty()) {
            return;
        }
        long count = movieAdminMapper.countPeopleByIds(personIds);
        if (count != personIds.size()) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " 包含不存在的人物");
        }
    }

    private void validateGenreIds(List<Long> genreIds) {
        if (genreIds.isEmpty()) {
            return;
        }
        long count = movieAdminMapper.countGenresByIds(genreIds);
        if (count != genreIds.size()) {
            throw new BusinessException(ErrorCode.COMMON_001, "genreIds 包含不存在的类型");
        }
    }

    private void validateTagIds(List<Long> tagIds) {
        if (tagIds.isEmpty()) {
            return;
        }
        long count = movieAdminMapper.countTagsByIds(tagIds);
        if (count != tagIds.size()) {
            throw new BusinessException(ErrorCode.COMMON_001, "tagIds 包含不存在的标签");
        }
    }

    private MoviePayload normalizePayload(MovieAdminUpsertRequest request, String fallbackStatus) {
        String title = normalizeRequiredText(request.title(), "title");
        String summary = normalizeRequiredText(request.summary(), "summary");
        String originalTitle = normalizeOptional(request.originalTitle());
        String posterUrl = normalizeOptional(request.posterUrl());
        LocalDate releaseDate = request.releaseDate();
        Integer runtimeMinutes = request.runtimeMinutes();
        String language = normalizeOptional(request.language());
        String region = normalizeOptional(request.region());
        String status = normalizeEditableStatus(request.status(), fallbackStatus);
        Integer releaseYear = releaseDate == null ? null : releaseDate.getYear();
        return new MoviePayload(
                title,
                originalTitle,
                summary,
                posterUrl,
                releaseDate,
                releaseYear,
                runtimeMinutes,
                language,
                region,
                status,
                normalizeIdList(request.directorIds(), "directorIds"),
                normalizeIdList(request.actorIds(), "actorIds"),
                normalizeIdList(request.genreIds(), "genreIds"),
                normalizeIdList(request.tagIds(), "tagIds"));
    }

    private String normalizeEditableStatus(String status, String fallbackStatus) {
        if (status == null || status.isBlank()) {
            if (fallbackStatus != null && !fallbackStatus.isBlank()) {
                return fallbackStatus;
            }
            return STATUS_OFFLINE;
        }
        String normalized = status.trim().toUpperCase();
        if (!EDITABLE_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "status 不合法");
        }
        return normalized;
    }

    private String normalizeQueryStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase();
        if (!QUERY_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.COMMON_001, "status 不合法");
        }
        return normalized;
    }

    private List<Long> normalizeIdList(List<Long> ids, String fieldName) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Set<Long> distinct = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id == null || id <= 0) {
                throw new BusinessException(ErrorCode.COMMON_001, fieldName + " invalid");
            }
            distinct.add(id);
        }
        return new ArrayList<>(distinct);
    }

    private String normalizeRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " 不能为空");
        }
        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private MovieEntity requireMovie(Long movieId) {
        MovieEntity movie = movieMapper.selectById(movieId);
        if (movie == null) {
            throw new BusinessException(ErrorCode.MOVIE_001);
        }
        return movie;
    }

    private AuthenticatedUser requireOperator() {
        return currentUserContext.currentUser()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
    }

    private MovieAdminVO toVO(MovieAdminProjection projection) {
        return MovieAdminVO.builder()
                .movieId(projection.getMovieId())
                .title(projection.getTitle())
                .releaseYear(projection.getReleaseYear())
                .status(projection.getStatus())
                .avgScore(projection.getAvgScore())
                .updatedAt(projection.getUpdatedAt())
                .build();
    }

    private List<Long> parseIdCsv(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .map(Long::parseLong)
                .toList();
    }

    private void evictMovieRelatedCaches(Long movieId) {
        cacheClient.deleteAll(List.of(
                RedisKeys.movieDetail(movieId),
                RedisKeys.movieCredits(movieId),
                RedisKeys.movieMedia(movieId)));
        deleteByPattern("movie:search:*");
        deleteByPattern("movie:rank:*");
        deleteByPattern("review:hot:*");
        deleteByPattern("analytics:overview:*");
        deleteByPattern("analytics:genre-distribution:*");
        deleteByPattern("analytics:release-trend:*");
        deleteByPattern("rec:hot:*");
        deleteByPattern("rec:similar:*");
        deleteByPattern("rec:user:*");
    }

    private void deleteByPattern(String pattern) {
        cacheClient.deleteAll(cacheClient.keys(pattern));
    }

    private void insertAuditLog(
            AuthenticatedUser operator,
            String actionType,
            Long targetId,
            Map<String, ?> before,
            Map<String, ?> after) {
        movieAdminMapper.insertAuditLog(
                idGenerator.nextId(),
                operator.userId(),
                operator.roleCode() == null ? ROLE_ADMIN : operator.roleCode(),
                actionType,
                TARGET_MOVIE,
                targetId,
                toJson(before),
                toJson(after),
                TraceIdContext.getTraceId());
    }

    private Map<String, Object> movieSnapshot(MovieEntity movie, MoviePayload payload) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("movieId", movie.getId());
        snapshot.put("sourceMovieCode", movie.getSourceMovieCode());
        snapshot.put("title", movie.getTitle());
        snapshot.put("originalTitle", movie.getOriginalTitle());
        snapshot.put("summary", movie.getSummary());
        snapshot.put("posterUrl", movie.getPosterUrl());
        snapshot.put("releaseDate", movie.getReleaseDate());
        snapshot.put("releaseYear", movie.getReleaseYear());
        snapshot.put("runtimeMinutes", movie.getRuntimeMinutes());
        snapshot.put("language", movie.getLanguage());
        snapshot.put("region", movie.getRegion());
        snapshot.put("status", movie.getStatus());
        if (payload != null) {
            snapshot.put("directorIds", payload.directorIds());
            snapshot.put("actorIds", payload.actorIds());
            snapshot.put("genreIds", payload.genreIds());
            snapshot.put("tagIds", payload.tagIds());
        }
        return snapshot;
    }

    private String toJson(Map<String, ?> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.SYSTEM_001, "审计日志序列化失败");
        }
    }

    private Long normalizeRequiredId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.COMMON_001, fieldName + " invalid");
        }
        return id;
    }

    private record MoviePayload(
            String title,
            String originalTitle,
            String summary,
            String posterUrl,
            LocalDate releaseDate,
            Integer releaseYear,
            Integer runtimeMinutes,
            String language,
            String region,
            String status,
            List<Long> directorIds,
            List<Long> actorIds,
            List<Long> genreIds,
            List<Long> tagIds) {
    }
}
