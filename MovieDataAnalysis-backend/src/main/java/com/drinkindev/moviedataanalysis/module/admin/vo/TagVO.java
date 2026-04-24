package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Builder;

@Builder
public record TagVO(
        @JsonSerialize(using = ToStringSerializer.class)
        Long tagId,
        String name,
        String tagType) {
}

