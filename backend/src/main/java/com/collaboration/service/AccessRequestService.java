package com.collaboration.service;

import com.collaboration.dto.response.AccessRequestResponse;
import com.collaboration.entity.DocumentPermission;

import java.util.List;

/**
 * Service contract for access request workflow.
 * Handles requesting, approving, and rejecting document access.
 */
public interface AccessRequestService {

    void requestAccess(Long documentId, Long userId, DocumentPermission.PermissionLevel role);

    void approveRequest(Long requestId, Long adminId, DocumentPermission.PermissionLevel grantedRole);

    void rejectRequest(Long requestId, Long adminId);

    List<AccessRequestResponse> getPendingRequests(Long documentId, Long adminId);

    List<AccessRequestResponse> getMyRequests(Long userId);

    List<AccessRequestResponse> getMyPendingRequests(Long adminId);
}
