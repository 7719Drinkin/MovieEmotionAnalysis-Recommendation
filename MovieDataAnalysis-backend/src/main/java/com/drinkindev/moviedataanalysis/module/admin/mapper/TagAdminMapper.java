package com.drinkindev.moviedataanalysis.module.admin.mapper;

import com.drinkindev.moviedataanalysis.module.admin.entity.TagEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TagAdminMapper {

    List<TagEntity> selectTags(@Param("tagType") String tagType);

    TagEntity selectById(@Param("tagId") Long tagId);

    long countByNameAndType(
            @Param("name") String name,
            @Param("tagType") String tagType,
            @Param("excludeId") Long excludeId);

    long countByMovieRelation(@Param("tagId") Long tagId);

    int insertTag(
            @Param("id") Long id,
            @Param("name") String name,
            @Param("tagType") String tagType);

    int updateTag(
            @Param("tagId") Long tagId,
            @Param("name") String name,
            @Param("tagType") String tagType);

    int deleteTag(@Param("tagId") Long tagId);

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

