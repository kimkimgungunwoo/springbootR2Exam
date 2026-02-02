package com.example.r2exam.Controller;

import com.example.r2exam.Service.ImageUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.awt.*;
import java.io.IOException;
import java.util.Map;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ImageUploadService imageUploadService;

    @PatchMapping(consumes = {"multipart/form-data"})
    public Map<String, String> upload(@RequestPart("file") MultipartFile file) throws IOException {
        String url = imageUploadService.uploadImage(file);
        return Map.of("url", url);
    }
}
