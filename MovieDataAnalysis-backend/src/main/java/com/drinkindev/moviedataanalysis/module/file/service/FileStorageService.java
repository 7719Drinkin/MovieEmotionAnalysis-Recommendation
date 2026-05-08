package com.drinkindev.moviedataanalysis.module.file.service;

import com.drinkindev.moviedataanalysis.module.file.vo.FileUploadVO;
import com.drinkindev.moviedataanalysis.module.file.vo.StoredFileResource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    FileUploadVO uploadImage(MultipartFile file);

    StoredFileResource loadImage(String storedFileName);
}
