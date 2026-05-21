package com.collaboration.service;

import com.collaboration.dto.response.DocumentResponse;
import com.collaboration.dto.response.DocumentVersionResponse;

import java.util.List;

/**
 * Service contract for document version management.
 */
public interface DocumentVersionService {

    List<DocumentVersionResponse> getVersionsByDocument(Long documentId, Long userId);

    DocumentVersionResponse getVersion(Long documentId, Integer versionNumber, Long userId);

    DocumentResponse restoreVersion(Long documentId, Integer versionNumber, Long userId);
}
