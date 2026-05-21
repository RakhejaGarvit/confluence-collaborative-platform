package com.collaboration.service.impl;

import com.collaboration.dto.response.AccessRequestResponse;
import com.collaboration.entity.*;
import com.collaboration.exception.ForbiddenException;
import com.collaboration.exception.ResourceNotFoundException;
import com.collaboration.mapper.AccessRequestMapper;
import com.collaboration.repository.*;
import com.collaboration.service.AccessRequestService;
import com.collaboration.service.DocumentPermissionService;
import com.collaboration.service.NotificationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AccessRequestServiceImpl implements AccessRequestService {

    private final AccessRequestRepository accessRequestRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentPermissionRepository permissionRepository;
    private final DocumentPermissionService permissionService;
    private final NotificationService notificationService;
    private final AccessRequestMapper accessRequestMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public AccessRequestServiceImpl(AccessRequestRepository accessRequestRepository,
                                    DocumentRepository documentRepository, UserRepository userRepository,
                                    DocumentPermissionRepository permissionRepository,
                                    DocumentPermissionService permissionService,
                                    NotificationService notificationService,
                                    AccessRequestMapper accessRequestMapper,
                                    SimpMessagingTemplate messagingTemplate) {
        this.accessRequestRepository = accessRequestRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.permissionRepository = permissionRepository;
        this.permissionService = permissionService;
        this.notificationService = notificationService;
        this.accessRequestMapper = accessRequestMapper;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public void requestAccess(Long documentId, Long userId, DocumentPermission.PermissionLevel role) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (doc.getOwner().getId().equals(userId)) throw new ForbiddenException("Admin already has full access");
        if (role == DocumentPermission.PermissionLevel.VIEWER) {
            if (permissionService.hasViewAccess(doc, userId)) {
                throw new ForbiddenException("You already have view access");
            }
        } else if (role == DocumentPermission.PermissionLevel.EDITOR) {
            if (permissionService.hasEditAccess(doc, userId)) {
                throw new ForbiddenException("You already have edit access");
            }
        } else if (role == DocumentPermission.PermissionLevel.ADMIN) {
            if (permissionService.isAdmin(doc, userId)) {
                throw new ForbiddenException("You already have admin access");
            }
        }
        accessRequestRepository.findByDocumentIdAndRequestedByIdAndStatus(documentId, userId, AccessRequest.RequestStatus.PENDING)
                .ifPresent(r -> { throw new ForbiddenException("Access request already pending"); });
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        AccessRequest request = AccessRequest.builder().document(doc).requestedBy(user)
                .admin(doc.getOwner()).requestedRole(role).build();
        accessRequestRepository.save(request);
        messagingTemplate.convertAndSend("/topic/notifications/" + doc.getOwner().getId(), "NEW_REQUEST");
    }

    @Override
    public void approveRequest(Long requestId, Long adminId, DocumentPermission.PermissionLevel grantedRole) {
        AccessRequest req = accessRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found"));
        if (!req.getDocument().getOwner().getId().equals(adminId)) throw new ForbiddenException("Only admin can approve");
        req.setStatus(AccessRequest.RequestStatus.APPROVED);
        req.setGrantedRole(grantedRole);
        messagingTemplate.convertAndSend("/topic/notifications/" + req.getRequestedBy().getId(), "REQUEST_APPROVED");
        notificationService.sendAccessApprovedNotification(req.getRequestedBy().getId(), req.getDocument().getTitle());
        java.util.Optional<DocumentPermission> existingPermOpt = permissionRepository.findByDocumentIdAndUserId(req.getDocument().getId(), req.getRequestedBy().getId())
                .stream().findFirst();
        if (existingPermOpt.isPresent()) {
            DocumentPermission perm = existingPermOpt.get();
            perm.setPermissionLevel(grantedRole);
            permissionRepository.save(perm);
        } else {
            DocumentPermission perm = DocumentPermission.builder().document(req.getDocument())
                    .user(req.getRequestedBy()).permissionLevel(grantedRole).build();
            permissionRepository.save(perm);
        }
        accessRequestRepository.save(req);
    }

    @Override
    public void rejectRequest(Long requestId, Long adminId) {
        AccessRequest req = accessRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found"));
        if (!req.getDocument().getOwner().getId().equals(adminId)) throw new ForbiddenException("Only admin can reject");
        req.setStatus(AccessRequest.RequestStatus.REJECTED);
        messagingTemplate.convertAndSend("/topic/notifications/" + req.getRequestedBy().getId(), "REQUEST_REJECTED");
        notificationService.sendAccessRejectedNotification(req.getRequestedBy().getId(), req.getDocument().getTitle());
        accessRequestRepository.save(req);
    }

    @Override @Transactional(readOnly = true)
    public List<AccessRequestResponse> getPendingRequests(Long documentId, Long adminId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!doc.getOwner().getId().equals(adminId)) throw new ForbiddenException("Only admin can view requests");
        return accessRequestRepository.findByDocumentIdAndStatus(documentId, AccessRequest.RequestStatus.PENDING)
                .stream().map(accessRequestMapper::toResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<AccessRequestResponse> getMyRequests(Long userId) {
        return accessRequestRepository.findByRequestedById(userId).stream().map(accessRequestMapper::toResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<AccessRequestResponse> getMyPendingRequests(Long adminId) {
        return accessRequestRepository.findByAdminIdAndStatus(adminId, AccessRequest.RequestStatus.PENDING)
                .stream().map(accessRequestMapper::toResponse).toList();
    }
}
