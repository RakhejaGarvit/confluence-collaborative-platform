package com.confluence.realtime;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PagePresenceService {

    // pageId -> set of usernames
    private final Map<Long, Set<String>> pageViewers = new ConcurrentHashMap<>();

    // sessionId -> pageId
    private final Map<String, Long> sessionPageMap = new ConcurrentHashMap<>();

    // sessionId -> username
    private final Map<String, String> sessionUserMap = new ConcurrentHashMap<>();
    public Long getPageIdBySession(String sessionId) {
        return sessionPageMap.get(sessionId);
    }



    public void addViewer(Long pageId, String username, String sessionId) {

        pageViewers
                .computeIfAbsent(pageId, k -> ConcurrentHashMap.newKeySet())
                .add(username);

        sessionPageMap.put(sessionId, pageId);
        sessionUserMap.put(sessionId, username);
    }

    public void removeViewerBySession(String sessionId) {

        Long pageId = sessionPageMap.remove(sessionId);
        String username = sessionUserMap.remove(sessionId);

        if (pageId != null && username != null) {

            Set<String> viewers = pageViewers.get(pageId);
            if (viewers != null) {
                viewers.remove(username);

                if (viewers.isEmpty()) {
                    pageViewers.remove(pageId);
                }
            }
        }
    }

    public Set<String> getViewers(Long pageId) {
        return pageViewers.getOrDefault(pageId, Set.of());
    }
}
