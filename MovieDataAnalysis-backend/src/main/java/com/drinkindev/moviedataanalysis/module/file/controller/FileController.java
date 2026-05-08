package com.drinkindev.moviedataanalysis.module.file.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.module.file.service.FileStorageService;
import com.drinkindev.moviedataanalysis.module.file.vo.FileUploadVO;
import com.drinkindev.moviedataanalysis.module.file.vo.StoredFileResource;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/files")
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping(path = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileUploadVO> uploadImage(@RequestPart("file") MultipartFile file) {
        return ApiResponse.success(fileStorageService.uploadImage(file));
    }

    @GetMapping("/images/{storedFileName:.+}")
    public ResponseEntity<Resource> loadImage(@PathVariable String storedFileName) {
        StoredFileResource storedFile = fileStorageService.loadImage(storedFileName);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedFile.contentType()))
                .cacheControl(CacheControl.noCache())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + storedFile.resource().getFilename() + "\"")
                .body(storedFile.resource());
    }
}
