package com.collaboration.mapper;

import com.collaboration.dto.response.AccessRequestResponse;
import com.collaboration.entity.AccessRequest;
import org.springframework.stereotype.Component;

@Component
public class AccessRequestMapper {

    public AccessRequestResponse toResponse(AccessRequest request) {
        String requestedByName = request.getRequestedBy().getFullName() != null
                ? request.getRequestedBy().getFullName()
                : request.getRequestedBy().getUsername();

        return AccessRequestResponse.builder()
                .id(request.getId())
                .documentId(request.getDocument().getId())
                .documentTitle(request.getDocument().getTitle())
                .requestedById(request.getRequestedBy().getId())
                .requestedByName(requestedByName)
                .requestedRole(request.getRequestedRole().name())
                .grantedRole(request.getGrantedRole() != null ? request.getGrantedRole().name() : null)
                .status(request.getStatus().name())
                .createdAt(request.getCreatedAt())
                .build();
    }
}
