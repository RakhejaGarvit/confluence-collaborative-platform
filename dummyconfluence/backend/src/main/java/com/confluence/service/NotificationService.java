package com.confluence.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public NotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Send notification when access request is approved
     */
    public void sendAccessApprovedNotification(Long userId, String pageTitle) {

        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "ACCESS_APPROVED");
        payload.put("message", "Your access request for '" + pageTitle + "' was approved.");
        payload.put("pageTitle", pageTitle);

        messagingTemplate.convertAndSend(
                "/topic/notifications/" + userId,
                payload
        );
    }

    /**
     * Send notification when access request is rejected
     */
    public void sendAccessRejectedNotification(Long userId, String pageTitle) {

        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "ACCESS_REJECTED");
        payload.put("message", "Your access request for '" + pageTitle + "' was rejected.");
        payload.put("pageTitle", pageTitle);

        messagingTemplate.convertAndSend(
                "/topic/notifications/" + userId,
                payload
        );
    }
}

