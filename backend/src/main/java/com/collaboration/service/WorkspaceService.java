package com.collaboration.service;

import com.collaboration.dto.request.WorkspaceRequest;
import com.collaboration.dto.response.WorkspaceResponse;

import java.util.List;

/**
 * Service contract for workspace management.
 */
public interface WorkspaceService {

    WorkspaceResponse createWorkspace(WorkspaceRequest request, Long ownerId);

    List<WorkspaceResponse> getAllWorkspaces();

    WorkspaceResponse getWorkspaceById(Long id);

    WorkspaceResponse getWorkspaceByKey(String key);

    WorkspaceResponse updateWorkspace(Long id, WorkspaceRequest request, Long userId);

    void deleteWorkspace(Long id, Long userId);
}
