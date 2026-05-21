package com.collaboration.service;

import com.collaboration.dto.request.CommentRequest;
import com.collaboration.dto.response.CommentResponse;

import java.util.List;

/**
 * Service contract for comment operations on documents.
 */
public interface CommentService {

    CommentResponse createComment(CommentRequest request, Long userId);

    List<CommentResponse> getCommentsByDocument(Long documentId, Long userId);

    CommentResponse resolveComment(Long commentId, Long userId);

    CommentResponse reopenComment(Long commentId, Long userId);

    void deleteComment(Long commentId, Long userId);
}
