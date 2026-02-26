package com.confluence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentDto {
    private Long id;
    private Long pageId;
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
