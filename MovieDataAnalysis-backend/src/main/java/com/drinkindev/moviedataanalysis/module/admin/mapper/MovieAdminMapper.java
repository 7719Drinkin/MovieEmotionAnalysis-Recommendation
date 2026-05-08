package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.MovieAdminProjection;
import com.drinkindev.moviedataanalysis.module.admin.entity.MovieAdminDetailProjection;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface MovieAdminMapper {

    long countMovies(
            @Param("keyword") String keyword,
            @Param("status") String status);

    List<MovieAdminProjection> selectMovies(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("offset") long offset,
            @Param("pageSize") long pageSize);

    MovieAdminDetailProjection selectMovieDetail(@Param("movieId") Long movieId);

    Long selectDefaultSourceId();

    int insertMovie(
            @Param("id") Long id,
            @Param("sourceMovieCode") String sourceMovieCode,
            @Param("title") String title,
            @Param("originalTitle") String originalTitle,
            @Param("summary") String summary,
            @Param("posterUrl") String posterUrl,
            @Param("releaseDate") LocalDate releaseDate,
            @Param("releaseYear") Integer releaseYear,
            @Param("runtimeMinutes") Integer runtimeMinutes,
            @Param("language") String language,
            @Param("region") String region,
            @Param("status") String status,
            @Param("sourceId") Long sourceId);

    int updateMovie(
            @Param("movieId") Long movieId,
            @Param("title") String title,
            @Param("originalTitle") String originalTitle,
            @Param("summary") String summary,
            @Param("posterUrl") String posterUrl,
            @Param("releaseDate") LocalDate releaseDate,
            @Param("releaseYear") Integer releaseYear,
            @Param("runtimeMinutes") Integer runtimeMinutes,
            @Param("language") String language,
            @Param("region") String region,
            @Param("status") String status);

    int updateMovieStatus(
            @Param("movieId") Long movieId,
            @Param("status") String status);

    long countPeopleByIds(@Param("ids") List<Long> ids);

    long countGenresByIds(@Param("ids") List<Long> ids);

    long countTagsByIds(@Param("ids") List<Long> ids);

    int deleteMovieGenres(@Param("movieId") Long movieId);

    int deleteMovieTags(@Param("movieId") Long movieId);

    int deleteMoviePeople(@Param("movieId") Long movieId);

    int insertMovieGenre(
            @Param("id") Long id,
            @Param("movieId") Long movieId,
            @Param("genreId") Long genreId);

    int insertMovieTag(
            @Param("id") Long id,
            @Param("movieId") Long movieId,
            @Param("tagId") Long tagId,
            @Param("weight") double weight);

    int insertMoviePerson(
            @Param("id") Long id,
            @Param("movieId") Long movieId,
            @Param("personId") Long personId,
            @Param("relationType") String relationType,
            @Param("sortNo") int sortNo);

    int insertAuditLog(
            @Param("id") Long id,
            @Param("operatorUserId") Long operatorUserId,
            @Param("operatorRole") String operatorRole,
            @Param("actionType") String actionType,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("beforeJson") String beforeJson,
            @Param("afterJson") String afterJson,
            @Param("traceId") String traceId);
}
