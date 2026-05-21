package com.collaboration.controller;

import com.collaboration.dto.request.CommentRequest;
import com.collaboration.dto.response.ApiResponse;
import com.collaboration.dto.response.CommentResponse;
import com.collaboration.security.SecurityUtils;
import com.collaboration.service.CommentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;
    private final SecurityUtils securityUtils;

    public CommentController(CommentService commentService, SecurityUtils securityUtils) {
        this.commentService = commentService;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CommentResponse>> createComment(
            @Valid @RequestBody CommentRequest request, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success("Comment created", commentService.createComment(request, userId)));
    }

    @GetMapping("/document/{documentId}")
    public ResponseEntity<ApiResponse<List<CommentResponse>>> getCommentsByDocument(
            @PathVariable Long documentId, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(commentService.getCommentsByDocument(documentId, userId)));
    }

    @PutMapping("/{id}/resolve")
    public ResponseEntity<ApiResponse<CommentResponse>> resolveComment(
            @PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(commentService.resolveComment(id, userId)));
    }

    @PutMapping("/{id}/reopen")
    public ResponseEntity<ApiResponse<CommentResponse>> reopenComment(
            @PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(commentService.reopenComment(id, userId)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteComment(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = securityUtils.getCurrentUserId(httpRequest);
        commentService.deleteComment(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Comment deleted", null));
    }
}
