package com.example.r2exam.Dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
public class PostRequestDto {

    @Schema(description = "생성될 docx 파일명 (확장자 제외)", example = "my-report")
    private String file_name;

    @Schema(description = "문서 제목 ({title} 치환)", example = "2024 연간 보고서")
    private String title;

    @Schema(description = "문서 본문 ({content} 치환)", example = "본 보고서는...")
    private String content;

    @Schema(description = "작성자명 ({name} 치환)", example = "홍길동")
    private String name;

    @Schema(description = "템플릿 이미지를 대체할 사진 (선택)", type = "string", format = "binary")
    private MultipartFile image;
}
