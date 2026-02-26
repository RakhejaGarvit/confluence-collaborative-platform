package com.confluence.controller;

import com.confluence.dto.PageDto;
import com.confluence.dto.PageVersionDto;
import com.confluence.security.JwtUtil;
import com.confluence.service.PageVersionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pages/{pageId}/versions")
@CrossOrigin(origins = "http://localhost:5173")
public class PageVersionController {
    
    @Autowired
    private PageVersionService versionService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new com.confluence.exception.ForbiddenException("Authentication required");
        }
        return jwtUtil.extractUserId(auth.substring(7));
    }

    @GetMapping
    public ResponseEntity<List<PageVersionDto>> getVersions(@PathVariable Long pageId, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(versionService.getVersionsByPage(pageId, userId));
    }

    @GetMapping("/{versionNumber}")
    public ResponseEntity<PageVersionDto> getVersion(@PathVariable Long pageId,
                                                     @PathVariable Integer versionNumber,
                                                     HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(versionService.getVersion(pageId, versionNumber, userId));
    }
    
    @PostMapping("/{versionNumber}/restore")
    public ResponseEntity<PageDto> restoreVersion(@PathVariable Long pageId,
                                                   @PathVariable Integer versionNumber,
                                                   HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(versionService.restoreVersion(pageId, versionNumber, userId));
    }
}
