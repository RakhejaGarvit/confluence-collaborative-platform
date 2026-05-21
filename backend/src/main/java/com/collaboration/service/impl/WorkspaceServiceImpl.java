package com.collaboration.service.impl;

import com.collaboration.dto.request.WorkspaceRequest;
import com.collaboration.dto.response.WorkspaceResponse;
import com.collaboration.entity.User;
import com.collaboration.entity.Workspace;
import com.collaboration.exception.BadRequestException;
import com.collaboration.exception.ForbiddenException;
import com.collaboration.exception.ResourceNotFoundException;
import com.collaboration.mapper.WorkspaceMapper;
import com.collaboration.repository.UserRepository;
import com.collaboration.repository.WorkspaceRepository;
import com.collaboration.service.WorkspaceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final WorkspaceMapper workspaceMapper;

    public WorkspaceServiceImpl(WorkspaceRepository workspaceRepository,
                                UserRepository userRepository,
                                WorkspaceMapper workspaceMapper) {
        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
        this.workspaceMapper = workspaceMapper;
    }

    @Override
    public WorkspaceResponse createWorkspace(WorkspaceRequest request, Long ownerId) {
        if (workspaceRepository.existsByWorkspaceKey(request.getKey())) {
            throw new BadRequestException("Workspace key already exists");
        }
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Workspace workspace = Workspace.builder()
                .name(request.getName())
                .workspaceKey(request.getKey())
                .description(request.getDescription())
                .owner(owner)
                .build();
        workspace = workspaceRepository.save(workspace);
        return workspaceMapper.toResponse(workspace);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkspaceResponse> getAllWorkspaces() {
        return workspaceRepository.findAll().stream()
                .map(workspaceMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceResponse getWorkspaceById(Long id) {
        Workspace workspace = workspaceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        return workspaceMapper.toResponse(workspace);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceResponse getWorkspaceByKey(String key) {
        Workspace workspace = workspaceRepository.findByWorkspaceKey(key)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        return workspaceMapper.toResponse(workspace);
    }

    @Override
    public WorkspaceResponse updateWorkspace(Long id, WorkspaceRequest request, Long userId) {
        Workspace workspace = workspaceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        if (!workspace.getOwner().getId().equals(userId)) {
            throw new ForbiddenException("Only workspace admin can update");
        }
        workspace.setName(request.getName());
        workspace.setDescription(request.getDescription());
        workspace = workspaceRepository.save(workspace);
        return workspaceMapper.toResponse(workspace);
    }

    @Override
    public void deleteWorkspace(Long id, Long userId) {
        Workspace workspace = workspaceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        if (!workspace.getOwner().getId().equals(userId)) {
            throw new ForbiddenException("Only workspace admin can delete");
        }
        workspaceRepository.delete(workspace);
    }
}
