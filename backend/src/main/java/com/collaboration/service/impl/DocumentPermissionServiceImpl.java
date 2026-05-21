package com.collaboration.service.impl;

import com.collaboration.entity.Document;
import com.collaboration.entity.DocumentPermission;
import com.collaboration.entity.DocumentPermission.PermissionLevel;
import com.collaboration.repository.DocumentPermissionRepository;
import com.collaboration.service.DocumentPermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of the RBAC permission matrix:
 *
 * | Action          | Admin | Editor | Viewer |
 * |-----------------|-------|--------|--------|
 * | Create Document | Yes   | Yes    | No     |
 * | Edit Document   | Yes   | Yes    | No     |
 * | Delete Document | Yes   | No     | No     |
 * | View Document   | Yes   | Yes    | Yes    |
 */
@Service
@Transactional(readOnly = true)
public class DocumentPermissionServiceImpl implements DocumentPermissionService {

    private final DocumentPermissionRepository permissionRepository;

    public DocumentPermissionServiceImpl(DocumentPermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    @Override
    public boolean isAdmin(Document document, Long userId) {
        return document.getOwner().getId().equals(userId);
    }

    @Override
    public boolean hasViewAccess(Document document, Long userId) {
        if (isAdmin(document, userId)) return true;
        return permissionRepository.existsByDocumentIdAndUserIdAndPermissionLevelIn(
                document.getId(), userId,
                List.of(PermissionLevel.ADMIN, PermissionLevel.EDITOR, PermissionLevel.VIEWER));
    }

    @Override
    public boolean hasEditAccess(Document document, Long userId) {
        if (isAdmin(document, userId)) return true;
        return permissionRepository.existsByDocumentIdAndUserIdAndPermissionLevelIn(
                document.getId(), userId,
                List.of(PermissionLevel.ADMIN, PermissionLevel.EDITOR));
    }

    @Override
    public boolean hasDeleteAccess(Document document, Long userId) {
        return isAdmin(document, userId);
    }

    @Override
    public List<DocumentPermission> getDocumentPermissions(Long documentId) {
        return permissionRepository.findByDocumentId(documentId);
    }
}
