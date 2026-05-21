package com.collaboration.service;

import com.collaboration.dto.response.DocumentResponse;

import java.util.List;

/**
 * Service contract for document management.
 * Handles CRUD, access control, search, and real-time notifications.
 */
public interface DocumentService {

    DocumentResponse createDocument(Long workspaceId, String title, String content, Long parentId, Long userId);

    DocumentResponse updateDocument(Long id, String title, String content, Long userId);

    DocumentResponse getDocumentById(Long id, Long userId);

    List<DocumentResponse> getDocumentsByWorkspace(Long workspaceId, Long userId);

    List<DocumentResponse> getRootDocumentsByWorkspace(Long workspaceId, Long userId);

    List<DocumentResponse> getChildDocuments(Long parentId, Long userId);

    void revokeAccess(Long documentId, Long targetUserId, Long currentUserId);

    void downgradeAccess(Long documentId, Long targetUserId, Long currentUserId);

    void deleteDocument(Long id, Long userId);

    List<DocumentResponse> searchDocuments(Long userId, String query);
}
