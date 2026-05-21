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
public class DocumentResponse {
    private Long id;
    private String title;
    private String content;
    private Long workspaceId;
    private String workspaceName;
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
    private Boolean isAdmin;
    private Boolean canEdit;
    private Boolean canView;
}
