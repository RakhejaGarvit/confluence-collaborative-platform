package com.collaboration.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessRequestResponse {
    private Long id;
    private Long documentId;
    private String documentTitle;
    private Long requestedById;
    private String requestedByName;
    private String requestedRole;
    private String grantedRole;
    private String status;
    private LocalDateTime createdAt;
}
