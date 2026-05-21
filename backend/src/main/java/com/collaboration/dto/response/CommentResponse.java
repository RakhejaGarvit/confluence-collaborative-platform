package com.collaboration.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentResponse {
    private Long id;
    private Long documentId;
    private String content;
    private String selectedText;
    private Integer startOffset;
    private Integer endOffset;
    private Long createdById;
    private String createdByName;
    private Boolean resolved;
    private LocalDateTime resolvedAt;
    private Long resolvedById;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
