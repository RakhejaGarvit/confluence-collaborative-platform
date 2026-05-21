package com.collaboration.mapper;

import com.collaboration.dto.response.DocumentVersionResponse;
import com.collaboration.entity.DocumentVersion;
import org.springframework.stereotype.Component;

@Component
public class DocumentVersionMapper {

    public DocumentVersionResponse toResponse(DocumentVersion version) {
        String createdByName = version.getCreatedBy().getFullName() != null
                ? version.getCreatedBy().getFullName()
                : version.getCreatedBy().getUsername();

        return DocumentVersionResponse.builder()
                .id(version.getId())
                .documentId(version.getDocument().getId())
                .versionNumber(version.getVersionNumber())
                .content(version.getContent())
                .title(version.getTitle())
                .createdById(version.getCreatedBy().getId())
                .createdByName(createdByName)
                .createdAt(version.getCreatedAt())
                .build();
    }
}
