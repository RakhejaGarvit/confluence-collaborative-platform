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
public class PageDto {
    private Long id;
    private String title;
    private String content;
    private Long spaceId;
    private String spaceName;
    private Long parentId;
    private String parentTitle;
    private Long ownerId;
    private String ownerName;
    private Long createdById;
    private String createdByName;
    private Long updatedById;
    private String updatedByName;
    private Long lastEditedById;
    private String lastEditedByName;
    private LocalDateTime lastEditedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isOwner;
    private Boolean canEdit;
    private Boolean canView;

}
