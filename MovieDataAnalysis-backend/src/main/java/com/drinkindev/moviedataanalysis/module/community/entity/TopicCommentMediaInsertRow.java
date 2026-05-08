package com.drinkindev.moviedataanalysis.module.community.entity;

public record TopicCommentMediaInsertRow(
        Long id,
        Long commentId,
        String mediaUrl,
        Integer sortNo
) {
}
