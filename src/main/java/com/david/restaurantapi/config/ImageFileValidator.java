package com.david.restaurantapi.config;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@Component
public class ImageFileValidator {

    private static final long MAX_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB

    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif");

    public boolean isValidSize(long size) {
        return size <= MAX_SIZE_BYTES;
    }

    public boolean isValidMimeType(String mimeType) {
        return ALLOWED_MIME_TYPES.contains(mimeType);
    }

    public boolean isValid(MultipartFile file) {
        if (file == null) {
            return false;
        }
        return isValidSize(file.getSize()) && isValidMimeType(file.getContentType());
    }
}