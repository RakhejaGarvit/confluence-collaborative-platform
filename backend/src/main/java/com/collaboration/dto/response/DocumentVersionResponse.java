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
public class DocumentVersionResponse {
    private Long id;
    private Long documentId;
    private Integer versionNumber;
    private String content;
    private String title;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
}
