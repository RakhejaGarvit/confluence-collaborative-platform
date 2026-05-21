package com.collaboration.service.impl;

import com.collaboration.service.NotificationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationServiceImpl(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public void sendAccessApprovedNotification(Long userId, String documentTitle) {
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + userId,
                Map.of("type", "ACCESS_APPROVED",
                       "message", "Your access request for '" + documentTitle + "' was approved.",
                       "documentTitle", documentTitle));
    }

    @Override
    public void sendAccessRejectedNotification(Long userId, String documentTitle) {
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + userId,
                Map.of("type", "ACCESS_REJECTED",
                       "message", "Your access request for '" + documentTitle + "' was rejected.",
                       "documentTitle", documentTitle));
    }
}
