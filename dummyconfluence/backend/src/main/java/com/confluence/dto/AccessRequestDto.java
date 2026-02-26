package com.confluence.dto;

import com.confluence.entity.AccessRequest;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AccessRequestDto {

    private Long id;

    private Long pageId;
    private String pageTitle;

    private Long requestedById;
    private String requestedByName;

    private String requestedRole;   // VIEW / EDIT

    //  ADD THIS FIELD
    private String grantedRole;

    private String status;          // PENDING / APPROVED / REJECTED

    private LocalDateTime createdAt;

    public static AccessRequestDto fromEntity(AccessRequest request) {
        return AccessRequestDto.builder()
                .id(request.getId())
                .pageId(request.getPage().getId())
                .pageTitle(request.getPage().getTitle())
                .requestedById(request.getRequestedBy().getId())
                .requestedByName(request.getRequestedBy().getUsername())
                .requestedRole(request.getRequestedRole().name())
                .grantedRole(
                        request.getGrantedRole() != null
                                ? request.getGrantedRole().name()
                                : null
                )
                .status(request.getStatus().name())
                .createdAt(request.getCreatedAt())
                .build();
    }
}
