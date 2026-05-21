package com.collaboration.websocket;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PresenceService {

    private final Map<Long, Set<String>> documentViewers = new ConcurrentHashMap<>();
    private final Map<String, Long> sessionDocumentMap = new ConcurrentHashMap<>();
    private final Map<String, String> sessionUserMap = new ConcurrentHashMap<>();

    public Long getDocumentIdBySession(String sessionId) {
        return sessionDocumentMap.get(sessionId);
    }

    public void addViewer(Long documentId, String username, String sessionId) {
        documentViewers.computeIfAbsent(documentId, k -> ConcurrentHashMap.newKeySet()).add(username);
        sessionDocumentMap.put(sessionId, documentId);
        sessionUserMap.put(sessionId, username);
    }

    public void removeViewerBySession(String sessionId) {
        Long documentId = sessionDocumentMap.remove(sessionId);
        String username = sessionUserMap.remove(sessionId);
        if (documentId != null && username != null) {
            Set<String> viewers = documentViewers.get(documentId);
            if (viewers != null) {
                viewers.remove(username);
                if (viewers.isEmpty()) {
                    documentViewers.remove(documentId);
                }
            }
        }
    }

    public Set<String> getViewers(Long documentId) {
        return documentViewers.getOrDefault(documentId, Set.of());
    }
}
