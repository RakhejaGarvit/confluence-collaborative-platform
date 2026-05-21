package com.collaboration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CommentRequest {
    @NotNull(message = "Document ID is required")
    private Long documentId;

    @NotBlank(message = "Content is required")
    private String content;

    private String selectedText;
    private Integer startOffset;
    private Integer endOffset;
}
