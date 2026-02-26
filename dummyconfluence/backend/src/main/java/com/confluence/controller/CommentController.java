package com.confluence.controller;

import com.confluence.dto.CommentDto;
import com.confluence.security.JwtUtil;
import com.confluence.service.CommentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@CrossOrigin(origins = "http://localhost:5173")
public class CommentController {
    
    @Autowired
    private CommentService commentService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new com.confluence.exception.ForbiddenException("Authentication required");
        }
        return jwtUtil.extractUserId(auth.substring(7));
    }
    
    @PostMapping
    public ResponseEntity<CommentDto> createComment(@RequestBody CommentDto commentDto, 
                                                     HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        CommentDto created = commentService.createComment(commentDto, userId);
        return ResponseEntity.ok(created);
    }
    
    @GetMapping("/page/{pageId}")
    public ResponseEntity<List<CommentDto>> getCommentsByPage(@PathVariable Long pageId, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(commentService.getCommentsByPage(pageId, userId));
    }
    
    @PutMapping("/{id}/resolve")
    public ResponseEntity<CommentDto> resolveComment(@PathVariable Long id, 
                                                      HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(commentService.resolveComment(id, userId));
    }
    

@PutMapping("/{id}/reopen")
public ResponseEntity<CommentDto> reopenComment(
        @PathVariable Long id,
        HttpServletRequest request) {

    Long userId = getUserIdFromRequest(request);
    return ResponseEntity.ok(commentService.reopenComment(id, userId));
}


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        commentService.deleteComment(id, userId);
        return ResponseEntity.noContent().build();
    }
}
