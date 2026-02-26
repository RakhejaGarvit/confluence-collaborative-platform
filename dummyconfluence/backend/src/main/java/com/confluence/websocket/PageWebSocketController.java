package com.confluence.websocket;

import com.confluence.dto.PageUpdateMessage;
import com.confluence.realtime.PagePresenceService;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;

@Controller
public class PageWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final PagePresenceService presenceService;

    public PageWebSocketController(SimpMessagingTemplate messagingTemplate,
                                   PagePresenceService presenceService) {
        this.messagingTemplate = messagingTemplate;
        this.presenceService = presenceService;
    }

    @MessageMapping("/page.update")
    public void handlePageUpdate(@Payload PageUpdateMessage message,
                                 Principal principal,
                                 SimpMessageHeaderAccessor headerAccessor) {

        Long pageId = message.getPageId();
        String sessionId = headerAccessor.getSessionId();

        String username;

        if (principal != null) {
            username = principal.getName();
        } else {
            username = message.getUsername(); // fallback from frontend
        }


        // ===== JOIN EVENT =====
        if ("JOIN".equals(message.getType())) {


            presenceService.addViewer(pageId, username, sessionId);
            System.out.println("JOIN: " + username + " | session: " + sessionId);
            System.out.println("Current viewers: " + presenceService.getViewers(pageId));


            messagingTemplate.convertAndSend(
                    "/topic/page/" + pageId + "/viewers",
                    presenceService.getViewers(pageId)
            );

            return;
        }

        // ===== NORMAL CONTENT UPDATE =====
        messagingTemplate.convertAndSend(
                "/topic/page/" + pageId,
                message
        );
    }

    // ===== AUTO REMOVE ON DISCONNECT =====

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {

        String sessionId = event.getSessionId();

        Long pageId = presenceService.getPageIdBySession(sessionId);

        presenceService.removeViewerBySession(sessionId);

        if (pageId != null) {
            messagingTemplate.convertAndSend(
                    "/topic/page/" + pageId + "/viewers",
                    presenceService.getViewers(pageId)
            );
        }
    }

}
