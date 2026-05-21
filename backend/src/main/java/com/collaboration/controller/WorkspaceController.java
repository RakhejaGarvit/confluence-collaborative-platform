package com.collaboration.controller;

import com.collaboration.dto.request.WorkspaceRequest;
import com.collaboration.dto.response.ApiResponse;
import com.collaboration.dto.response.WorkspaceResponse;
import com.collaboration.security.SecurityUtils;
import com.collaboration.service.WorkspaceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;
    private final SecurityUtils securityUtils;

    public WorkspaceController(WorkspaceService workspaceService, SecurityUtils securityUtils) {
        this.workspaceService = workspaceService;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WorkspaceResponse>> createWorkspace(
            @Valid @RequestBody WorkspaceRequest request, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success("Workspace created", workspaceService.createWorkspace(request, userId)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<WorkspaceResponse>>> getAllWorkspaces() {
        return ResponseEntity.ok(ApiResponse.success(workspaceService.getAllWorkspaces()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> getWorkspaceById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(workspaceService.getWorkspaceById(id)));
    }

    @GetMapping("/key/{key}")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> getWorkspaceByKey(@PathVariable String key) {
        return ResponseEntity.ok(ApiResponse.success(workspaceService.getWorkspaceByKey(key)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> updateWorkspace(
            @PathVariable Long id, @Valid @RequestBody WorkspaceRequest request, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success("Workspace updated", workspaceService.updateWorkspace(id, request, userId)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteWorkspace(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        workspaceService.deleteWorkspace(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Workspace deleted", null));
    }
}
