package com.collaboration.service;

import com.collaboration.entity.Document;
import com.collaboration.entity.DocumentPermission;

import java.util.List;

/**
 * Service contract for document-level permission checks.
 * Implements the RBAC matrix: Admin / Editor / Viewer.
 */
public interface DocumentPermissionService {

    boolean isAdmin(Document document, Long userId);

    boolean hasViewAccess(Document document, Long userId);

    boolean hasEditAccess(Document document, Long userId);

    boolean hasDeleteAccess(Document document, Long userId);

    List<DocumentPermission> getDocumentPermissions(Long documentId);
}
