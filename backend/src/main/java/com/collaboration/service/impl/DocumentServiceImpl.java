package com.collaboration.service.impl;

import com.collaboration.dto.response.DocumentResponse;
import com.collaboration.entity.*;
import com.collaboration.exception.ForbiddenException;
import com.collaboration.exception.ResourceNotFoundException;
import com.collaboration.mapper.DocumentMapper;
import com.collaboration.repository.*;
import com.collaboration.service.DocumentPermissionService;
import com.collaboration.service.DocumentService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final DocumentVersionRepository versionRepository;
    private final DocumentPermissionRepository permissionRepository;
    private final DocumentPermissionService permissionService;
    private final DocumentMapper documentMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public DocumentServiceImpl(DocumentRepository documentRepository,
                               WorkspaceRepository workspaceRepository,
                               UserRepository userRepository,
                               DocumentVersionRepository versionRepository,
                               DocumentPermissionRepository permissionRepository,
                               DocumentPermissionService permissionService,
                               DocumentMapper documentMapper,
                               SimpMessagingTemplate messagingTemplate) {
        this.documentRepository = documentRepository;
        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
        this.versionRepository = versionRepository;
        this.permissionRepository = permissionRepository;
        this.permissionService = permissionService;
        this.documentMapper = documentMapper;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public DocumentResponse createDocument(Long workspaceId, String title, String content,
                                           Long parentId, Long userId) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace not found"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Document parent = null;
        if (parentId != null) {
            parent = documentRepository.findById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent document not found"));
        }
        Document document = Document.builder()
                .title(title).content(content != null ? content : "{}")
                .workspace(workspace).parentDocument(parent)
                .owner(user).createdBy(user).updatedBy(user)
                .build();
        document = documentRepository.save(document);
        createVersion(document, user);
        return documentMapper.toResponse(document, userId, permissionService);
    }

    @Override
    public DocumentResponse updateDocument(Long id, String title, String content, Long userId) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.hasEditAccess(document, userId)) {
            throw new ForbiddenException("You do not have permission to edit this document");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        createVersion(document, user);
        document.setTitle(title);
        document.setContent(content);
        document.setUpdatedBy(user);
        document.setLastEditedBy(user);
        document.setLastEditedAt(LocalDateTime.now());
        document = documentRepository.save(document);
        return documentMapper.toResponse(document, userId, permissionService);
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse getDocumentById(Long id, Long userId) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));

        // If user has access, return full document
        if (permissionService.hasViewAccess(document, userId)) {
            return documentMapper.toResponse(document, userId, permissionService);
        }

        // If no access, return metadata only (no content) so frontend can show "Ask Access"
        return documentMapper.toResponseWithoutContent(document, userId, permissionService);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> getDocumentsByWorkspace(Long workspaceId, Long userId) {
        // Show ALL documents in workspace so users can discover and request access
        return documentRepository.findByWorkspaceId(workspaceId)
                .stream().map(d -> documentMapper.toResponse(d, userId, permissionService))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> getRootDocumentsByWorkspace(Long workspaceId, Long userId) {
        // Show ALL root documents so users can discover and request access
        return documentRepository.findByWorkspaceIdAndParentDocumentIsNull(workspaceId)
                .stream().map(d -> documentMapper.toResponse(d, userId, permissionService))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> getChildDocuments(Long parentId, Long userId) {
        return documentRepository.findByParentDocumentId(parentId)
                .stream().map(d -> documentMapper.toResponse(d, userId, permissionService))
                .collect(Collectors.toList());
    }

    @Override
    public void revokeAccess(Long documentId, Long targetUserId, Long currentUserId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.isAdmin(document, currentUserId)) {
            throw new ForbiddenException("Only admin can revoke access");
        }
        if (document.getOwner().getId().equals(targetUserId)) {
            throw new ForbiddenException("Cannot revoke admin access");
        }
        DocumentPermission permission = permissionRepository
                .findByDocumentIdAndUserId(documentId, targetUserId)
                .stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Access not found"));
        permissionRepository.delete(permission);
        messagingTemplate.convertAndSend(
                "/topic/document/" + documentId,
                Map.of("type", "ACCESS_REVOKED", "documentId", documentId));
    }

    @Override
    public void downgradeAccess(Long documentId, Long targetUserId, Long currentUserId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.isAdmin(document, currentUserId)) {
            throw new ForbiddenException("Only admin can modify access");
        }
        if (document.getOwner().getId().equals(targetUserId)) {
            throw new ForbiddenException("Cannot modify admin access");
        }
        DocumentPermission permission = permissionRepository
                .findByDocumentIdAndUserId(documentId, targetUserId)
                .stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Access not found"));
        if (permission.getPermissionLevel() == DocumentPermission.PermissionLevel.VIEWER) {
            throw new ForbiddenException("User already has VIEWER permission");
        }
        permission.setPermissionLevel(DocumentPermission.PermissionLevel.VIEWER);
        permissionRepository.save(permission);
        messagingTemplate.convertAndSend(
                "/topic/document/" + documentId,
                Map.of("type", "ACCESS_UPDATED", "documentId", documentId));
    }

    @Override
    public void deleteDocument(Long id, Long userId) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.hasDeleteAccess(document, userId)) {
            throw new ForbiddenException("Only the document admin can delete this document");
        }
        permissionRepository.deleteByDocumentId(id);
        documentRepository.delete(document);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> searchDocuments(Long userId, String query) {
        if (query == null || query.trim().isEmpty()) return List.of();
        return documentRepository.searchAllByTitle(query.trim())
                .stream().map(d -> {
                    if (permissionService.hasViewAccess(d, userId)) {
                        return documentMapper.toResponse(d, userId, permissionService);
                    } else {
                        return documentMapper.toResponseWithoutContent(d, userId, permissionService);
                    }
                })
                .collect(Collectors.toList());
    }

    // ===== Private helper (business logic stays in impl) =====

    private void createVersion(Document document, User user) {
        Integer nextVersion = versionRepository
                .findFirstByDocumentIdOrderByVersionNumberDesc(document.getId())
                .map(v -> v.getVersionNumber() + 1).orElse(1);
        DocumentVersion version = DocumentVersion.builder()
                .document(document).versionNumber(nextVersion)
                .content(document.getContent()).title(document.getTitle())
                .createdBy(user).build();
        versionRepository.save(version);
    }
}
