package com.drinkindev.moviedataanalysis.module.community.entity;

public record ReviewMediaInsertRow(
        Long id,
        Long reviewId,
        String mediaUrl,
        Integer sortNo
) {
}
