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
public class PageVersionDto {
    private Long id;
    private Long pageId;
    private Integer versionNumber;
    private String content;
    private String title;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
}
