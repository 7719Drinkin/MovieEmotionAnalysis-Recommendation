package com.drinkindev.moviedataanalysis.module.file.service.impl;

import com.drinkindev.moviedataanalysis.common.enums.ErrorCode;
import com.drinkindev.moviedataanalysis.common.exception.BusinessException;
import com.drinkindev.moviedataanalysis.common.util.IdGenerator;
import com.drinkindev.moviedataanalysis.config.properties.FileStorageProperties;
import com.drinkindev.moviedataanalysis.module.auth.support.CurrentUserContext;
import com.drinkindev.moviedataanalysis.module.file.entity.FileResourceEntity;
import com.drinkindev.moviedataanalysis.module.file.mapper.FileResourceMapper;
import com.drinkindev.moviedataanalysis.module.file.service.FileStorageService;
import com.drinkindev.moviedataanalysis.module.file.vo.FileUploadVO;
import com.drinkindev.moviedataanalysis.module.file.vo.StoredFileResource;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class LocalFileStorageService implements FileStorageService {

    private static final String CATEGORY_IMAGE = "IMAGE";
    private static final String STORAGE_LOCAL = "LOCAL";
    private static final String STATUS_ACTIVE = "ACTIVE";

    private final FileStorageProperties properties;
    private final FileResourceMapper fileResourceMapper;
    private final CurrentUserContext currentUserContext;
    private final IdGenerator idGenerator;

    @Override
    @Transactional
    public FileUploadVO uploadImage(MultipartFile file) {
        Long userId = currentUserContext.requireCurrentUserId();
        validateImage(file);

        Long fileId = idGenerator.nextId();
        String originalFileName = sanitizeOriginalFileName(file.getOriginalFilename());
        String extension = extractExtension(originalFileName);
        String storedFileName = fileId + "." + extension;
        String contentType = normalizeContentType(file.getContentType());
        Path imageRoot = imageRoot();
        Path targetPath = imageRoot.resolve(storedFileName).normalize();
        if (!targetPath.startsWith(imageRoot)) {
            throw new BusinessException(ErrorCode.FILE_001, "文件路径不合法");
        }

        try {
            Files.createDirectories(imageRoot);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.FILE_003, "文件写入失败");
        }

        String fileUrl = publicUrlPrefix() + "/images/" + storedFileName;
        FileResourceEntity entity = new FileResourceEntity();
        entity.setId(fileId);
        entity.setOwnerUserId(userId);
        entity.setOriginalFileName(originalFileName);
        entity.setStoredFileName(storedFileName);
        entity.setFileUrl(fileUrl);
        entity.setFileSize(file.getSize());
        entity.setContentType(contentType);
        entity.setFileCategory(CATEGORY_IMAGE);
        entity.setStorageType(STORAGE_LOCAL);
        entity.setStoragePath(targetPath.toAbsolutePath().toString());
        entity.setStatus(STATUS_ACTIVE);
        fileResourceMapper.insert(entity);

        return FileUploadVO.builder()
                .fileId(fileId)
                .fileName(originalFileName)
                .fileUrl(fileUrl)
                .fileSize(file.getSize())
                .contentType(contentType)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFileResource loadImage(String storedFileName) {
        String normalizedFileName = sanitizeStoredFileName(storedFileName);
        FileResourceEntity entity = fileResourceMapper.selectActiveByStoredFileName(normalizedFileName);
        if (entity == null) {
            throw new BusinessException(ErrorCode.FILE_002);
        }
        Path path = imageRoot().resolve(entity.getStoredFileName()).normalize();
        if (!path.startsWith(imageRoot()) || !Files.isRegularFile(path)) {
            throw new BusinessException(ErrorCode.FILE_002);
        }
        try {
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new BusinessException(ErrorCode.FILE_002);
            }
            return new StoredFileResource(resource, entity.getContentType());
        } catch (MalformedURLException exception) {
            throw new BusinessException(ErrorCode.FILE_002);
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.FILE_001, "上传文件不能为空");
        }
        if (file.getSize() > properties.getMaxImageSize()) {
            throw new BusinessException(ErrorCode.FILE_001, "图片大小不能超过 " + properties.getMaxImageSize() + " 字节");
        }
        String originalFileName = sanitizeOriginalFileName(file.getOriginalFilename());
        String extension = extractExtension(originalFileName);
        String contentType = normalizeContentType(file.getContentType());
        Set<String> allowedExtensions = normalizedSet(properties.getAllowedImageExtensions());
        Set<String> allowedContentTypes = normalizedSet(properties.getAllowedImageContentTypes());
        if (!allowedExtensions.contains(extension)) {
            throw new BusinessException(ErrorCode.FILE_001, "不支持的图片扩展名");
        }
        if (!allowedContentTypes.contains(contentType)) {
            throw new BusinessException(ErrorCode.FILE_001, "不支持的图片 MIME 类型");
        }
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = inputStream.readNBytes(16);
            if (!hasMatchingImageSignature(header, extension)) {
                throw new BusinessException(ErrorCode.FILE_001, "图片文件内容与扩展名不匹配");
            }
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.FILE_001, "图片读取失败");
        }
    }

    private boolean hasMatchingImageSignature(byte[] header, String extension) {
        return switch (extension) {
            case "jpg", "jpeg" -> header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
            case "png" -> header.length >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47
                    && header[4] == 0x0D
                    && header[5] == 0x0A
                    && header[6] == 0x1A
                    && header[7] == 0x0A;
            case "gif" -> header.length >= 6
                    && header[0] == 0x47
                    && header[1] == 0x49
                    && header[2] == 0x46
                    && header[3] == 0x38
                    && (header[4] == 0x37 || header[4] == 0x39)
                    && header[5] == 0x61;
            case "webp" -> header.length >= 12
                    && header[0] == 0x52
                    && header[1] == 0x49
                    && header[2] == 0x46
                    && header[3] == 0x46
                    && header[8] == 0x57
                    && header[9] == 0x45
                    && header[10] == 0x42
                    && header[11] == 0x50;
            default -> false;
        };
    }

    private Path imageRoot() {
        return Path.of(properties.getUploadRoot()).resolve("images").toAbsolutePath().normalize();
    }

    private String publicUrlPrefix() {
        String prefix = properties.getPublicUrlPrefix();
        if (prefix == null || prefix.isBlank()) {
            return "/api/v1/files";
        }
        String normalized = prefix.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private String sanitizeOriginalFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new BusinessException(ErrorCode.FILE_001, "文件名不能为空");
        }
        String normalized = Path.of(fileName).getFileName().toString().trim();
        if (normalized.isBlank() || normalized.length() > 255 || normalized.contains("..")) {
            throw new BusinessException(ErrorCode.FILE_001, "文件名不合法");
        }
        return normalized;
    }

    private String sanitizeStoredFileName(String fileName) {
        String normalized = sanitizeOriginalFileName(fileName);
        if (normalized.contains("/") || normalized.contains("\\")) {
            throw new BusinessException(ErrorCode.FILE_001, "文件名不合法");
        }
        return normalized;
    }

    private String extractExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            throw new BusinessException(ErrorCode.FILE_001, "图片必须包含扩展名");
        }
        return fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new BusinessException(ErrorCode.FILE_001, "MIME 类型不能为空");
        }
        return contentType.trim().toLowerCase(Locale.ROOT);
    }

    private Set<String> normalizedSet(Iterable<String> values) {
        Set<String> normalized = new java.util.HashSet<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                normalized.add(value.trim().toLowerCase(Locale.ROOT));
            }
        }
        return normalized;
    }
}
