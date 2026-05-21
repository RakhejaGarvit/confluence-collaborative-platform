package com.collaboration.mapper;

import com.collaboration.dto.response.WorkspaceResponse;
import com.collaboration.entity.Workspace;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceMapper {

    public WorkspaceResponse toResponse(Workspace workspace) {
        String ownerName = workspace.getOwner().getFullName() != null
                ? workspace.getOwner().getFullName()
                : workspace.getOwner().getUsername();

        return WorkspaceResponse.builder()
                .id(workspace.getId())
                .name(workspace.getName())
                .key(workspace.getWorkspaceKey())
                .description(workspace.getDescription())
                .ownerId(workspace.getOwner().getId())
                .ownerName(ownerName)
                .createdAt(workspace.getCreatedAt())
                .updatedAt(workspace.getUpdatedAt())
                .build();
    }
}
