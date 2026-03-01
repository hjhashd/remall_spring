package com.remall.service.impl;

import com.remall.service.FileUploadService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;

@Service
public class FileUploadServiceImpl implements FileUploadService {

    @Value("${file.upload.path:./uploads/}")
    private String baseUploadPath;

    @Override
    public String uploadProductImage(MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new RuntimeException("Only image files are allowed");
        }

        try {
            // Use the configured base upload path and append our specific path
            String uploadDir = baseUploadPath.endsWith("/") ? baseUploadPath + "images/products/"
                    : baseUploadPath + "/images/products/";

            // Normalize path, fallback to user.dir if path is relative without ./
            if (uploadDir.startsWith("./")) {
                uploadDir = System.getProperty("user.dir") + uploadDir.substring(1);
            }

            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : ".jpg";
            String newFilename = UUID.randomUUID().toString() + extension;

            File dest = new File(dir, newFilename);
            file.transferTo(dest);

            return "/uploads/images/products/" + newFilename;
        } catch (IOException e) {
            throw new RuntimeException("Upload failed", e);
        }
    }
}
