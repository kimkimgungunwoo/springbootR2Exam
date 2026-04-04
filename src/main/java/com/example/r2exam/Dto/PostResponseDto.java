package com.example.r2exam.Dto;

import com.example.r2exam.Entity.Post;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

@Getter
public class PostResponseDto {

    @Schema(description = "생성된 Post ID")
    private final Long postId;

    @Schema(description = "R2 버킷에 업로드된 docx 파일의 공개 URL")
    private final String url;

    public PostResponseDto(Post post) {
        this.postId = post.getPostId();
        this.url = post.getUrl();
    }
}
