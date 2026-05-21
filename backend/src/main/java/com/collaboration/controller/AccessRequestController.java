package com.collaboration.controller;

import com.collaboration.dto.response.AccessRequestResponse;
import com.collaboration.dto.response.ApiResponse;
import com.collaboration.entity.DocumentPermission;
import com.collaboration.security.SecurityUtils;
import com.collaboration.service.AccessRequestService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AccessRequestController {

    private final AccessRequestService accessRequestService;
    private final SecurityUtils securityUtils;

    public AccessRequestController(AccessRequestService accessRequestService, SecurityUtils securityUtils) {
        this.accessRequestService = accessRequestService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/documents/{documentId}/request-access")
    public ResponseEntity<ApiResponse<Void>> requestAccess(
            @PathVariable Long documentId, @RequestBody RoleRequest roleRequest, HttpServletRequest httpRequest) {
        DocumentPermission.PermissionLevel role =
                DocumentPermission.PermissionLevel.valueOf(roleRequest.getRole().toUpperCase());
        accessRequestService.requestAccess(documentId, securityUtils.getCurrentUserId(httpRequest), role);
        return ResponseEntity.ok(ApiResponse.success("Access request submitted", null));
    }

    @GetMapping("/documents/{documentId}/access-requests")
    public ResponseEntity<ApiResponse<List<AccessRequestResponse>>> getPendingRequests(
            @PathVariable Long documentId, HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.success(
                accessRequestService.getPendingRequests(documentId, securityUtils.getCurrentUserId(httpRequest))));
    }

    @PostMapping("/access-requests/{id}/approve")
    public ResponseEntity<ApiResponse<Void>> approve(
            @PathVariable Long id, @RequestBody RoleRequest roleRequest, HttpServletRequest httpRequest) {
        DocumentPermission.PermissionLevel grantedRole =
                DocumentPermission.PermissionLevel.valueOf(roleRequest.getRole().toUpperCase());
        accessRequestService.approveRequest(id, securityUtils.getCurrentUserId(httpRequest), grantedRole);
        return ResponseEntity.ok(ApiResponse.success("Request approved", null));
    }

    @PostMapping("/access-requests/{id}/reject")
    public ResponseEntity<ApiResponse<Void>> reject(@PathVariable Long id, HttpServletRequest httpRequest) {
        accessRequestService.rejectRequest(id, securityUtils.getCurrentUserId(httpRequest));
        return ResponseEntity.ok(ApiResponse.success("Request rejected", null));
    }

    @GetMapping("/access-requests/my-pending")
    public ResponseEntity<ApiResponse<List<AccessRequestResponse>>> getMyPending(HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.success(
                accessRequestService.getMyPendingRequests(securityUtils.getCurrentUserId(httpRequest))));
    }

    @GetMapping("/access-requests/my-requests")
    public ResponseEntity<ApiResponse<List<AccessRequestResponse>>> getMyRequests(HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.success(
                accessRequestService.getMyRequests(securityUtils.getCurrentUserId(httpRequest))));
    }

    public static class RoleRequest {
        private String role;
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }
}
