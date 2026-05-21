package com.collaboration.service.impl;

import com.collaboration.dto.request.CommentRequest;
import com.collaboration.dto.response.CommentResponse;
import com.collaboration.entity.Comment;
import com.collaboration.entity.Document;
import com.collaboration.entity.User;
import com.collaboration.exception.ForbiddenException;
import com.collaboration.exception.ResourceNotFoundException;
import com.collaboration.mapper.CommentMapper;
import com.collaboration.repository.CommentRepository;
import com.collaboration.repository.DocumentRepository;
import com.collaboration.repository.UserRepository;
import com.collaboration.service.CommentService;
import com.collaboration.service.DocumentPermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentPermissionService permissionService;
    private final CommentMapper commentMapper;

    public CommentServiceImpl(CommentRepository commentRepository, DocumentRepository documentRepository,
                              UserRepository userRepository, DocumentPermissionService permissionService,
                              CommentMapper commentMapper) {
        this.commentRepository = commentRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.permissionService = permissionService;
        this.commentMapper = commentMapper;
    }

    @Override
    public CommentResponse createComment(CommentRequest request, Long userId) {
        Document doc = documentRepository.findById(request.getDocumentId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.hasViewAccess(doc, userId))
            throw new ForbiddenException("No access to comment");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Comment c = Comment.builder().document(doc).content(request.getContent())
                .selectedText(request.getSelectedText()).startOffset(request.getStartOffset())
                .endOffset(request.getEndOffset()).createdBy(user).resolved(false).build();
        return commentMapper.toResponse(commentRepository.save(c));
    }

    @Override @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsByDocument(Long documentId, Long userId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!permissionService.hasViewAccess(doc, userId))
            throw new ForbiddenException("No access");
        return commentRepository.findByDocumentIdOrderByCreatedAtDesc(documentId)
                .stream().map(commentMapper::toResponse).collect(Collectors.toList());
    }

    @Override
    public CommentResponse resolveComment(Long commentId, Long userId) {
        Comment c = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        Document doc = c.getDocument();
        if (!(permissionService.isAdmin(doc, userId) || c.getCreatedBy().getId().equals(userId)
              || permissionService.hasEditAccess(doc, userId)))
            throw new ForbiddenException("Cannot resolve");
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        c.setResolved(true); c.setResolvedAt(LocalDateTime.now()); c.setResolvedBy(user);
        return commentMapper.toResponse(commentRepository.save(c));
    }

    @Override
    public CommentResponse reopenComment(Long commentId, Long userId) {
        Comment c = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        Document doc = c.getDocument();
        if (!(permissionService.isAdmin(doc, userId) || c.getCreatedBy().getId().equals(userId)
              || permissionService.hasEditAccess(doc, userId)))
            throw new ForbiddenException("Cannot reopen");
        c.setResolved(false); c.setResolvedAt(null); c.setResolvedBy(null);
        return commentMapper.toResponse(commentRepository.save(c));
    }

    @Override
    public void deleteComment(Long commentId, Long userId) {
        Comment c = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        if (!(permissionService.isAdmin(c.getDocument(), userId) || c.getCreatedBy().getId().equals(userId)))
            throw new ForbiddenException("Only creator or admin can delete");
        commentRepository.delete(c);
    }
}
