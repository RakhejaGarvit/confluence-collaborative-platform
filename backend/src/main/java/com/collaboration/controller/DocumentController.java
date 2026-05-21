package com.collaboration.controller;

import com.collaboration.dto.request.DocumentRequest;
import com.collaboration.dto.response.ApiResponse;
import com.collaboration.dto.response.DocumentResponse;
import com.collaboration.security.SecurityUtils;
import com.collaboration.service.DocumentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final SecurityUtils securityUtils;

    public DocumentController(DocumentService documentService, SecurityUtils securityUtils) {
        this.documentService = documentService;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<DocumentResponse>> createDocument(
            @Valid @RequestBody DocumentRequest request, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        DocumentResponse doc = documentService.createDocument(
                request.getWorkspaceId(), request.getTitle(), request.getContent(), request.getParentId(), userId);
        return ResponseEntity.ok(ApiResponse.success("Document created", doc));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DocumentResponse>> getDocumentById(
            @PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(documentService.getDocumentById(id, userId)));
    }

    @GetMapping("/workspace/{workspaceId}")
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> getDocumentsByWorkspace(
            @PathVariable Long workspaceId, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(documentService.getDocumentsByWorkspace(workspaceId, userId)));
    }

    @GetMapping("/workspace/{workspaceId}/root")
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> getRootDocuments(
            @PathVariable Long workspaceId, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(documentService.getRootDocumentsByWorkspace(workspaceId, userId)));
    }

    @GetMapping("/parent/{parentId}")
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> getChildDocuments(
            @PathVariable Long parentId, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(documentService.getChildDocuments(parentId, userId)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> searchDocuments(
            @RequestParam(value = "q", required = false) String q, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(documentService.searchDocuments(userId, q == null ? "" : q)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<DocumentResponse>> updateDocument(
            @PathVariable Long id, @RequestBody DocumentRequest request, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success("Document updated",
                documentService.updateDocument(id, request.getTitle(), request.getContent(), userId)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        documentService.deleteDocument(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Document deleted", null));
    }

    @DeleteMapping("/{documentId}/access/{userId}")
    public ResponseEntity<ApiResponse<Void>> revokeAccess(
            @PathVariable Long documentId, @PathVariable Long userId, HttpServletRequest httpRequest) {
        Long currentUserId = securityUtils.getCurrentUserId(httpRequest);
        documentService.revokeAccess(documentId, userId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("Access revoked", null));
    }

    @PutMapping("/{documentId}/access/{userId}/downgrade")
    public ResponseEntity<ApiResponse<Void>> downgradeAccess(
            @PathVariable Long documentId, @PathVariable Long userId, HttpServletRequest httpRequest) {
        Long currentUserId = securityUtils.getCurrentUserId(httpRequest);
        documentService.downgradeAccess(documentId, userId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success("Access downgraded", null));
    }
}
