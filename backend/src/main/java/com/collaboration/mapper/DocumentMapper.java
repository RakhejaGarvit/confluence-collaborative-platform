package com.collaboration.mapper;

import com.collaboration.dto.response.DocumentResponse;
import com.collaboration.entity.Document;
import com.collaboration.service.DocumentPermissionService;
import org.springframework.stereotype.Component;

@Component
public class DocumentMapper {

    public DocumentResponse toResponse(Document doc, Long userId, DocumentPermissionService permService) {
        String ownerName = resolveName(doc.getOwner().getFullName(), doc.getOwner().getUsername());
        String createdByName = resolveName(doc.getCreatedBy().getFullName(), doc.getCreatedBy().getUsername());
        String updatedByName = resolveName(doc.getUpdatedBy().getFullName(), doc.getUpdatedBy().getUsername());

        String lastEditedByName = doc.getLastEditedBy() != null
                ? resolveName(doc.getLastEditedBy().getFullName(), doc.getLastEditedBy().getUsername())
                : updatedByName;

        DocumentResponse.DocumentResponseBuilder builder = DocumentResponse.builder()
                .id(doc.getId())
                .title(doc.getTitle())
                .content(doc.getContent())
                .workspaceId(doc.getWorkspace().getId())
                .workspaceName(doc.getWorkspace().getName())
                .ownerId(doc.getOwner().getId())
                .ownerName(ownerName)
                .createdById(doc.getCreatedBy().getId())
                .createdByName(createdByName)
                .updatedById(doc.getUpdatedBy().getId())
                .updatedByName(updatedByName)
                .lastEditedById(doc.getLastEditedBy() != null
                        ? doc.getLastEditedBy().getId()
                        : doc.getUpdatedBy().getId())
                .lastEditedByName(lastEditedByName)
                .lastEditedAt(doc.getLastEditedAt() != null
                        ? doc.getLastEditedAt()
                        : doc.getUpdatedAt())
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .isAdmin(permService.isAdmin(doc, userId))
                .canEdit(permService.hasEditAccess(doc, userId))
                .canView(permService.hasViewAccess(doc, userId));

        if (doc.getParentDocument() != null) {
            builder.parentId(doc.getParentDocument().getId())
                    .parentTitle(doc.getParentDocument().getTitle());
        }

        return builder.build();
    }

    /**
     * Returns document metadata WITHOUT content — for users who don't have access yet.
     * This allows the frontend to show the "Ask Access" button.
     */
    public DocumentResponse toResponseWithoutContent(Document doc, Long userId, DocumentPermissionService permService) {
        String ownerName = resolveName(doc.getOwner().getFullName(), doc.getOwner().getUsername());

        return DocumentResponse.builder()
                .id(doc.getId())
                .title(doc.getTitle())
                .content(null) // No content for unauthorized users
                .workspaceId(doc.getWorkspace().getId())
                .workspaceName(doc.getWorkspace().getName())
                .ownerId(doc.getOwner().getId())
                .ownerName(ownerName)
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .isAdmin(false)
                .canEdit(false)
                .canView(false) // Explicitly no access
                .build();
    }

    private String resolveName(String fullName, String username) {
        return fullName != null ? fullName : username;
    }
}
