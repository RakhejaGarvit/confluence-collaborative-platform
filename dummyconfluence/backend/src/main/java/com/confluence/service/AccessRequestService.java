package com.confluence.service;

import com.confluence.dto.AccessRequestDto;
import com.confluence.entity.*;
import com.confluence.exception.ForbiddenException;
import com.confluence.exception.NotFoundException;
import com.confluence.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.messaging.simp.SimpMessagingTemplate;


import java.util.List;

@Service
@Transactional
public class AccessRequestService {

    @Autowired
    private AccessRequestRepository accessRequestRepository;

    @Autowired
    private PageRepository pageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PageAccessRepository pageAccessRepository;

    @Autowired
    private PageAccessService pageAccessService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private SimpMessagingTemplate messagingTemplate;



    /* =====================================================
        USER REQUEST ACCESS
       ===================================================== */
    public void requestAccess(Long pageId, Long userId,
                              PageAccess.AccessPermission role) {

        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (page.getOwner().getId().equals(userId)) {
            throw new ForbiddenException("Owner already has full access");
        }

        if (pageAccessService.canView(page, userId)) {
            throw new ForbiddenException("You already have access");
        }

        accessRequestRepository
                .findByPageIdAndRequestedByIdAndStatus(
                        pageId,
                        userId,
                        AccessRequest.RequestStatus.PENDING
                )
                .ifPresent(r -> {
                    throw new ForbiddenException("Access request already pending");
                });

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        AccessRequest request = AccessRequest.builder()
                .page(page)
                .requestedBy(user)
                .owner(page.getOwner()) //  important
                .requestedRole(role)
                .build();

        accessRequestRepository.save(request);

        //  Real-time notify owner
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + page.getOwner().getId(),
                "NEW_REQUEST"
        );

    }

    /* =====================================================
       OWNER APPROVES REQUEST (WITH OVERRIDE SUPPORT)
       ===================================================== */
    public void approveRequest(Long requestId,
                               Long ownerId,
                               PageAccess.AccessPermission grantedRole) {

        AccessRequest request = accessRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Request not found"));

        if (!request.getPage().getOwner().getId().equals(ownerId)) {
            throw new ForbiddenException("Only owner can approve");
        }

        request.setStatus(AccessRequest.RequestStatus.APPROVED);
        //  Real-time notify requester
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + request.getRequestedBy().getId(),
                "REQUEST_APPROVED"
        );

        notificationService.sendAccessApprovedNotification(
                request.getRequestedBy().getId(),
                request.getPage().getTitle()
        );

        request.setGrantedRole(grantedRole);

        // Check if user already has access
        boolean alreadyExists = pageAccessRepository
                .existsByPageIdAndUserId(
                        request.getPage().getId(),
                        request.getRequestedBy().getId()
                );

        if (!alreadyExists) {
            PageAccess access = PageAccess.builder()
                    .page(request.getPage())
                    .user(request.getRequestedBy())
                    .permission(grantedRole)
                    .build();

            pageAccessRepository.save(access);
        }

        accessRequestRepository.save(request);
    }

    /* =====================================================
        OWNER REJECTS REQUEST
       ===================================================== */
    public void rejectRequest(Long requestId, Long ownerId) {

        AccessRequest request = accessRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Request not found"));

        if (!request.getPage().getOwner().getId().equals(ownerId)) {
            throw new ForbiddenException("Only owner can reject");
        }

        request.setStatus(AccessRequest.RequestStatus.REJECTED);

        //  Real-time notify requester
        messagingTemplate.convertAndSend(
                "/topic/notifications/" + request.getRequestedBy().getId(),
                "REQUEST_REJECTED"
        );

        notificationService.sendAccessRejectedNotification(
                request.getRequestedBy().getId(),
                request.getPage().getTitle()
        );


        accessRequestRepository.save(request);
    }

    /* =====================================================
        OWNER VIEW PENDING REQUESTS
       ===================================================== */
    public List<AccessRequestDto> getPendingRequests(Long pageId, Long ownerId) {

        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!page.getOwner().getId().equals(ownerId)) {
            throw new ForbiddenException("Only owner can view requests");
        }

        return accessRequestRepository
                .findByPageIdAndStatus(pageId, AccessRequest.RequestStatus.PENDING)
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    /* =====================================================
        REQUESTER VIEW THEIR REQUEST STATUS
       ===================================================== */
    public List<AccessRequestDto> getMyRequests(Long userId) {

        return accessRequestRepository
                .findByRequestedById(userId)
                .stream()
                .map(this::mapToDto)
                .toList();
    }
    public List<AccessRequestDto> getMyPendingRequests(Long ownerId) {
        return accessRequestRepository
                .findByOwnerIdAndStatus(
                        ownerId,
                        AccessRequest.RequestStatus.PENDING
                )
                .stream()
                .map(this::mapToDto)
                .toList();
    }


    /* =====================================================
       DTO MAPPING
       ===================================================== */
    private AccessRequestDto mapToDto(AccessRequest request) {

        return AccessRequestDto.builder()
                .id(request.getId())
                .pageId(request.getPage().getId())
                .pageTitle(request.getPage().getTitle())
                .requestedById(request.getRequestedBy().getId())
                .requestedByName(
                        request.getRequestedBy().getFullName() != null ?
                                request.getRequestedBy().getFullName() :
                                request.getRequestedBy().getUsername()
                )
                .requestedRole(request.getRequestedRole().name())
                .grantedRole(
                        request.getGrantedRole() != null ?
                                request.getGrantedRole().name() : null
                )
                .status(request.getStatus().name())
                .createdAt(request.getCreatedAt())
                .build();
    }
}
