package com.example.r2exam.Controller;

import com.example.r2exam.Dto.PostRequestDto;
import com.example.r2exam.Dto.PostResponseDto;
import com.example.r2exam.Service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Post", description = "Word(.docx) 파일 생성 및 R2 업로드")
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    @Operation(
            summary = "Post 생성",
            description = "템플릿 docx에 제목/내용/이름/이미지를 채워 R2에 업로드하고 Post를 저장합니다.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)
            )
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PostResponseDto createPost(
            @Parameter(description = "multipart/form-data 요청 필드들")
            @ModelAttribute PostRequestDto dto
    ) throws Exception {
        return postService.createPost(dto);
    }
}
