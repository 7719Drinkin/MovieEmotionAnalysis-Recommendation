package com.drinkindev.moviedataanalysis.module.file.vo;

import org.springframework.core.io.Resource;

public record StoredFileResource(
        Resource resource,
        String contentType) {
}
