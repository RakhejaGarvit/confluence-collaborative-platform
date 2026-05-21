package com.collaboration.service.impl;

import com.collaboration.dto.response.DocumentResponse;
import com.collaboration.dto.response.DocumentVersionResponse;
import com.collaboration.entity.Document;
import com.collaboration.entity.DocumentVersion;
import com.collaboration.exception.ForbiddenException;
import com.collaboration.exception.ResourceNotFoundException;
import com.collaboration.mapper.DocumentVersionMapper;
import com.collaboration.repository.DocumentRepository;
import com.collaboration.repository.DocumentVersionRepository;
import com.collaboration.service.DocumentPermissionService;
import com.collaboration.service.DocumentService;
import com.collaboration.service.DocumentVersionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class DocumentVersionServiceImpl implements DocumentVersionService {

    private final DocumentVersionRepository versionRepository;
    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final DocumentPermissionService permissionService;
    private final DocumentVersionMapper versionMapper;

    public DocumentVersionServiceImpl(DocumentVersionRepository versionRepository,
                                      DocumentRepository documentRepository,
                                      DocumentService documentService,
                                      DocumentPermissionService permissionService,
                                      DocumentVersionMapper versionMapper) {
        this.versionRepository = versionRepository;
        this.documentRepository = documentRepository;
        this.documentService = documentService;
        this.permissionService = permissionService;
        this.versionMapper = versionMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentVersionResponse> getVersionsByDocument(Long documentId, Long userId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.hasViewAccess(document, userId)) {
            throw new ForbiddenException("You do not have access to this document");
        }
        return versionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId).stream()
                .map(versionMapper::toResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentVersionResponse getVersion(Long documentId, Integer versionNumber, Long userId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.hasViewAccess(document, userId)) {
            throw new ForbiddenException("You do not have access to this document");
        }
        DocumentVersion version = versionRepository
                .findByDocumentIdAndVersionNumber(documentId, versionNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        return versionMapper.toResponse(version);
    }

    @Override
    public DocumentResponse restoreVersion(Long documentId, Integer versionNumber, Long userId) {
        DocumentVersion version = versionRepository
                .findByDocumentIdAndVersionNumber(documentId, versionNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        return documentService.updateDocument(documentId, version.getTitle(), version.getContent(), userId);
    }
}
