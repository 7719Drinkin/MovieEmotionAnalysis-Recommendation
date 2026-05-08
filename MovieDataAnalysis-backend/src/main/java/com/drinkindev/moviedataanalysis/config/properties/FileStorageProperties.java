package com.drinkindev.moviedataanalysis.config.properties;

import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.file")
public class FileStorageProperties {

    private String uploadRoot = ".local/uploads";

    private String publicUrlPrefix = "/api/v1/files";

    private long maxImageSize = 5L * 1024L * 1024L;

    private List<String> allowedImageContentTypes = List.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif");

    private List<String> allowedImageExtensions = List.of("jpg", "jpeg", "png", "webp", "gif");
}
