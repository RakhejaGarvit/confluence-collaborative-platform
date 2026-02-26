package com.confluence.controller;

import com.confluence.dto.AccessRequestDto;
import com.confluence.entity.PageAccess;
import com.confluence.security.JwtUtil;
import com.confluence.service.AccessRequestService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
@RequestMapping("/api")
public class AccessRequestController {

    @Autowired
    private AccessRequestService accessRequestService;

    @Autowired
    private JwtUtil jwtUtil;

    private Long getUserId(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new RuntimeException("Authentication required");
        }
        return jwtUtil.extractUserId(auth.substring(7));
    }

    /* =====================================================
        USER REQUEST ACCESS
       ===================================================== */
    @PostMapping("/pages/{pageId}/request-access")
    public void requestAccess(
            @PathVariable Long pageId,
            @RequestBody RoleRequest roleRequest,
            HttpServletRequest request
    ) {
        PageAccess.AccessPermission role =
                PageAccess.AccessPermission.valueOf(roleRequest.getRole().toUpperCase());

        accessRequestService.requestAccess(
                pageId,
                getUserId(request),
                role
        );
    }

    /* =====================================================
        OWNER VIEW PENDING REQUESTS
       ===================================================== */
    @GetMapping("/pages/{pageId}/access-requests")
    public List<AccessRequestDto> getPendingRequests(
            @PathVariable Long pageId,
            HttpServletRequest request
    ) {
        return accessRequestService.getPendingRequests(
                pageId,
                getUserId(request)
        );
    }

    /* =====================================================
       OWNER APPROVES (WITH OVERRIDE)
       ===================================================== */
    @PostMapping("/access-requests/{id}/approve")
    public void approve(
            @PathVariable Long id,
            @RequestBody RoleRequest roleRequest,
            HttpServletRequest request
    ) {
        PageAccess.AccessPermission grantedRole =
                PageAccess.AccessPermission.valueOf(roleRequest.getRole().toUpperCase());

        accessRequestService.approveRequest(
                id,
                getUserId(request),
                grantedRole
        );
    }

    /* =====================================================
        OWNER REJECTS
       ===================================================== */
    @PostMapping("/access-requests/{id}/reject")
    public void reject(
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        accessRequestService.rejectRequest(
                id,
                getUserId(request)
        );
    }
    /* =====================================================
    OWNER GET ALL MY PENDING REQUESTS (NOTIFICATION)
   ===================================================== */
    @GetMapping("/access-requests/my-pending")
    public List<AccessRequestDto> getMyPending(
            HttpServletRequest request
    ) {
        return accessRequestService.getMyPendingRequests(
                getUserId(request)
        );
    }
    /* =====================================================
       USER VIEW THEIR REQUESTS (ALL STATUS)
       ===================================================== */
    @GetMapping("/access-requests/my-requests")
    public List<AccessRequestDto> getMyRequests(HttpServletRequest request) {
        return accessRequestService.getMyRequests(
                getUserId(request)
        );
    }


    /* =====================================================
       DTO FOR ROLE
       ===================================================== */
    public static class RoleRequest {
        private String role;

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }
}
