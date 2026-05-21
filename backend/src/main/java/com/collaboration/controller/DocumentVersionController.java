package com.collaboration.controller;

import com.collaboration.dto.response.ApiResponse;
import com.collaboration.dto.response.DocumentResponse;
import com.collaboration.dto.response.DocumentVersionResponse;
import com.collaboration.security.SecurityUtils;
import com.collaboration.service.DocumentVersionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents/{documentId}/versions")
public class DocumentVersionController {

    private final DocumentVersionService versionService;
    private final SecurityUtils securityUtils;

    public DocumentVersionController(DocumentVersionService versionService, SecurityUtils securityUtils) {
        this.versionService = versionService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentVersionResponse>>> getVersions(
            @PathVariable Long documentId, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(versionService.getVersionsByDocument(documentId, userId)));
    }

    @GetMapping("/{versionNumber}")
    public ResponseEntity<ApiResponse<DocumentVersionResponse>> getVersion(
            @PathVariable Long documentId, @PathVariable Integer versionNumber, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(versionService.getVersion(documentId, versionNumber, userId)));
    }

    @PostMapping("/{versionNumber}/restore")
    public ResponseEntity<ApiResponse<DocumentResponse>> restoreVersion(
            @PathVariable Long documentId, @PathVariable Integer versionNumber, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success("Version restored", versionService.restoreVersion(documentId, versionNumber, userId)));
    }
}
