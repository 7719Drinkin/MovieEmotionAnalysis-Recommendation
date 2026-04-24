package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.movie.entity.GenreEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface GenreAdminMapper {

    List<GenreEntity> selectGenres();

    GenreEntity selectById(@Param("genreId") Long genreId);

    long countByName(
            @Param("name") String name,
            @Param("excludeId") Long excludeId);

    long countByMovieRelation(@Param("genreId") Long genreId);

    int insertGenre(
            @Param("id") Long id,
            @Param("name") String name,
            @Param("parentId") Long parentId,
            @Param("sortNo") int sortNo);

    int updateGenre(
            @Param("genreId") Long genreId,
            @Param("name") String name,
            @Param("parentId") Long parentId,
            @Param("sortNo") int sortNo);

    int deleteGenre(@Param("genreId") Long genreId);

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

