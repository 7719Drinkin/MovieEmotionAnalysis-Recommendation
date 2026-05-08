package com.drinkindev.moviedataanalysis.module.file.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Builder;

@Builder
public record FileUploadVO(
        @JsonSerialize(using = ToStringSerializer.class) Long fileId,
        String fileName,
        String fileUrl,
        Long fileSize,
        String contentType) {
}
