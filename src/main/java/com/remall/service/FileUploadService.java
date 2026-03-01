package com.remall.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileUploadService {
    String uploadProductImage(MultipartFile file);
}
