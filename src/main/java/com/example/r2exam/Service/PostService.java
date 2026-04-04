package com.example.r2exam.Service;

import com.example.r2exam.Dto.PostRequestDto;
import com.example.r2exam.Dto.PostResponseDto;
import com.example.r2exam.Entity.Post;
import com.example.r2exam.Repository.PostRepository;
import com.example.r2exam.Util.ImageCompressUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostService {

    private final DocxGeneratorService docxGeneratorService;
    private final ImageUploadService imageUploadService;
    private final PostRepository postRepository;

    private static final int IMG_MAX_W = 1200;
    private static final int IMG_MAX_H = 900;
    private static final float IMG_QUALITY = 0.85f;

    public PostResponseDto createPost(PostRequestDto dto) throws Exception {
        // 이미지 압축 (업로드된 경우)
        byte[] imageBytes = null;
        MultipartFile image = dto.getImage();
        if (image != null && !image.isEmpty()) {
            imageBytes = ImageCompressUtil.compressToJpeg(
                    image.getInputStream(), IMG_MAX_W, IMG_MAX_H, IMG_QUALITY
            );
        }

        // docx 생성
        byte[] docxBytes = docxGeneratorService.generate(
                dto.getTitle(),
                dto.getContent(),
                dto.getName(),
                imageBytes
        );

        // R2 업로드
        String safeFileName = sanitizeFileName(dto.getFile_name());
        String key = "posts/" + safeFileName + ".docx";
        String url = imageUploadService.uploadFile(
                docxBytes, key,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        );

        // Post 저장
        Post post = postRepository.save(new Post(url));
        return new PostResponseDto(post);
    }

    private String sanitizeFileName(String name) {
        if (name == null || name.isBlank()) return "document";
        return name.replaceAll("[^a-zA-Z0-9._\\-가-힣]", "_");
    }
}
