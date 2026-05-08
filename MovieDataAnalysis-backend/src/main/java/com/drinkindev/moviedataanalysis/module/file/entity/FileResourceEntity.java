package com.drinkindev.moviedataanalysis.module.file.entity;

import lombok.Data;

@Data
public class FileResourceEntity {

    private Long id;

    private Long ownerUserId;

    private String originalFileName;

    private String storedFileName;

    private String fileUrl;

    private Long fileSize;

    private String contentType;

    private String fileCategory;

    private String storageType;

    private String storagePath;

    private String status;
}
