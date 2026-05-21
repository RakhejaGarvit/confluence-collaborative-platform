package com.collaboration.service;

/**
 * Service contract for sending real-time notifications to users.
 */
public interface NotificationService {

    void sendAccessApprovedNotification(Long userId, String documentTitle);

    void sendAccessRejectedNotification(Long userId, String documentTitle);
}
