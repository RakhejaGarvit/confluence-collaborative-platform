package com.collaboration.websocket;

import com.collaboration.dto.DocumentUpdateMessage;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;

@Controller
public class DocumentWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final PresenceService presenceService;

    public DocumentWebSocketController(SimpMessagingTemplate messagingTemplate, PresenceService presenceService) {
        this.messagingTemplate = messagingTemplate;
        this.presenceService = presenceService;
    }

    @MessageMapping("/document.update")
    public void handleDocumentUpdate(@Payload DocumentUpdateMessage message,
                                     Principal principal,
                                     SimpMessageHeaderAccessor headerAccessor) {
        Long documentId = message.getDocumentId();
        String sessionId = headerAccessor.getSessionId();
        String username = principal != null ? principal.getName() : message.getUsername();

        if ("JOIN".equals(message.getType())) {
            presenceService.addViewer(documentId, username, sessionId);
            messagingTemplate.convertAndSend(
                    "/topic/document/" + documentId + "/viewers",
                    presenceService.getViewers(documentId));
            return;
        }

        messagingTemplate.convertAndSend("/topic/document/" + documentId, message);
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        Long documentId = presenceService.getDocumentIdBySession(sessionId);
        presenceService.removeViewerBySession(sessionId);
        if (documentId != null) {
            messagingTemplate.convertAndSend(
                    "/topic/document/" + documentId + "/viewers",
                    presenceService.getViewers(documentId));
        }
    }
}
