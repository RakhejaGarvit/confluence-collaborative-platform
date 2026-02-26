package com.confluence.controller;

import com.confluence.dto.PageDto;
import com.confluence.security.JwtUtil;
import com.confluence.service.PageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pages")
@CrossOrigin(origins = "http://localhost:5173")
public class PageController {

    @Autowired
    private PageService pageService;

    @Autowired
    private JwtUtil jwtUtil;

    private Long getUserIdFromRequest(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new com.confluence.exception.ForbiddenException("Authentication required");
        }
        return jwtUtil.extractUserId(auth.substring(7));
    }

    /* =============================
       CREATE PAGE
       ============================= */
    @PostMapping
    public ResponseEntity<PageDto> createPage(
            @RequestBody PageDto pageDto,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        PageDto created = pageService.createPage(pageDto, userId);
        return ResponseEntity.ok(created);
    }

    /* =============================
       GET PAGE BY ID
       ============================= */
    @GetMapping("/{id}")
    public ResponseEntity<PageDto> getPageById(
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        PageDto page = pageService.getPageById(id, userId);
        return ResponseEntity.ok(page);
    }

    /* =============================
       GET PAGES BY SPACE
       ============================= */
    @GetMapping("/space/{spaceId}")
    public ResponseEntity<List<PageDto>> getPagesBySpace(
            @PathVariable Long spaceId,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(
                pageService.getPagesBySpace(spaceId, userId)
        );
    }

    @GetMapping("/space/{spaceId}/root")
    public ResponseEntity<List<PageDto>> getRootPagesBySpace(
            @PathVariable Long spaceId,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(
                pageService.getRootPagesBySpace(spaceId, userId)
        );
    }

    /* =============================
       GET CHILD PAGES
       ============================= */
    @GetMapping("/parent/{parentId}")
    public ResponseEntity<List<PageDto>> getChildPages(
            @PathVariable Long parentId,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(
                pageService.getChildPages(parentId, userId)
        );
    }

    /* =============================
       SEARCH
       ============================= */
    @GetMapping("/search")
    public ResponseEntity<List<PageDto>> searchPages(
            @RequestParam(value = "q", required = false) String q,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(
                pageService.searchPages(userId, q == null ? "" : q)
        );
    }

    /* =============================
       UPDATE PAGE
       ============================= */
    @PutMapping("/{id}")
    public ResponseEntity<PageDto> updatePage(
            @PathVariable Long id,
            @RequestBody PageDto pageDto,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(
                pageService.updatePage(id, pageDto, userId)
        );
    }

    /* =============================
       DELETE PAGE
       ============================= */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePage(
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        Long userId = getUserIdFromRequest(request);
        pageService.deletePage(id, userId);
        return ResponseEntity.noContent().build();
    }
    /* =============================
   REVOKE ACCESS (OWNER ONLY)
   ============================= */
    @DeleteMapping("/{pageId}/access/{userId}")
    public ResponseEntity<Void> revokeAccess(
            @PathVariable Long pageId,
            @PathVariable Long userId,
            HttpServletRequest request
    ) {
        Long currentUserId = getUserIdFromRequest(request);

        pageService.revokeAccess(pageId, userId, currentUserId);

        return ResponseEntity.noContent().build();
    }
    /* =============================
   DOWNGRADE EDIT TO VIEW
   ============================= */
    @PutMapping("/{pageId}/access/{userId}/downgrade")
    public ResponseEntity<Void> downgradeAccess(
            @PathVariable Long pageId,
            @PathVariable Long userId,
            HttpServletRequest request
    ) {
        Long currentUserId = getUserIdFromRequest(request);

        pageService.downgradeAccess(pageId, userId, currentUserId);

        return ResponseEntity.noContent().build();
    }


}
