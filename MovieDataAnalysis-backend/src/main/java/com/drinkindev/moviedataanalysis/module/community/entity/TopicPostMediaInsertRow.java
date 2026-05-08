package com.drinkindev.moviedataanalysis.module.community.entity;

public record TopicPostMediaInsertRow(
        Long id,
        Long topicId,
        String mediaUrl,
        Integer sortNo
) {
}
