package com.confluence.service;

import com.confluence.dto.CommentDto;
import com.confluence.entity.Comment;
import com.confluence.entity.Page;
import com.confluence.entity.User;
import com.confluence.exception.ForbiddenException;
import com.confluence.exception.NotFoundException;
import com.confluence.repository.CommentRepository;
import com.confluence.repository.PageRepository;
import com.confluence.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PageRepository pageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PageAccessService pageAccessService;

    public CommentDto createComment(CommentDto commentDto, Long userId) {
        Page page = pageRepository.findById(commentDto.getPageId())
                .orElseThrow(() -> new NotFoundException("Page not found"));


        if (!pageAccessService.canView(page, userId)) {

            throw new ForbiddenException("You do not have access to comment on this page");
        }
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Comment comment = Comment.builder()
                .page(page)
                .content(commentDto.getContent())
                .selectedText(commentDto.getSelectedText())
                .startOffset(commentDto.getStartOffset())
                .endOffset(commentDto.getEndOffset())
                .createdBy(user)
                .resolved(false)
                .build();
        
        comment = commentRepository.save(comment);
        return mapToDto(comment);
    }
    
    public List<CommentDto> getCommentsByPage(Long pageId, Long userId) {
//        if (!pageAccessService.canView(pageId, userId)) {
        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!pageAccessService.canView(page, userId)) {

            throw new ForbiddenException("You do not have access to this page");
        }
        return commentRepository.findByPageIdOrderByCreatedAtDesc(pageId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }
    
//    public CommentDto resolveComment(Long commentId, Long userId) {
//        Comment comment = commentRepository.findById(commentId)
//                .orElseThrow(() -> new RuntimeException("Comment not found"));
//        if (!pageAccessService.canView(comment.getPage(), userId)) {
//            throw new ForbiddenException("You do not have access to this page");
//        }
//
//
//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        comment.setResolved(true);
//        comment.setResolvedAt(LocalDateTime.now());
//        comment.setResolvedBy(user);
//
//        comment = commentRepository.save(comment);
//        return mapToDto(comment);
//    }
public CommentDto resolveComment(Long commentId, Long userId) {

    Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new NotFoundException("Comment not found"));

    Page page = comment.getPage();

    boolean isOwner = page.getOwner().getId().equals(userId);
    boolean isCommentCreator = comment.getCreatedBy().getId().equals(userId);
    boolean canEdit = pageAccessService.canEdit(page, userId);

    if (!(isOwner || isCommentCreator || canEdit)) {
        throw new ForbiddenException("You do not have permission to resolve this comment");
    }

    User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("User not found"));

    comment.setResolved(true);
    comment.setResolvedAt(LocalDateTime.now());
    comment.setResolvedBy(user);

    return mapToDto(commentRepository.save(comment));
}


//    public CommentDto reopenComment(Long commentId, Long userId) {
//        Comment comment = commentRepository.findById(commentId)
//                .orElseThrow(() -> new RuntimeException("Comment not found"));
//        if (!pageAccessService.canView(comment.getPage(), userId)) {
//            throw new ForbiddenException("You do not have access to this page");
//        }
//
//
//        comment.setResolved(false);
//        comment.setResolvedAt(null);
//        comment.setResolvedBy(null);
//
//        comment = commentRepository.save(comment);
//        return mapToDto(comment);
//    }
public CommentDto reopenComment(Long commentId, Long userId) {

    Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new NotFoundException("Comment not found"));

    Page page = comment.getPage();

    boolean isOwner = page.getOwner().getId().equals(userId);
    boolean isCommentCreator = comment.getCreatedBy().getId().equals(userId);
    boolean canEdit = pageAccessService.canEdit(page, userId);

    if (!(isOwner || isCommentCreator || canEdit)) {
        throw new ForbiddenException("You do not have permission to reopen this comment");
    }

    comment.setResolved(false);
    comment.setResolvedAt(null);
    comment.setResolvedBy(null);

    return mapToDto(commentRepository.save(comment));
}


//    public void deleteComment(Long commentId, Long userId) {
//        Comment comment = commentRepository.findById(commentId)
//                .orElseThrow(() -> new RuntimeException("Comment not found"));
//        if (!pageAccessService.canView(comment.getPage(), userId)) {
//            throw new ForbiddenException("You do not have access to this page");
//        }
//
//        if (!comment.getCreatedBy().getId().equals(userId)) {
//            throw new RuntimeException("Only comment creator can delete");
//        }
//
//        commentRepository.delete(comment);
//    }
public void deleteComment(Long commentId, Long userId) {

    Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new NotFoundException("Comment not found"));

    Page page = comment.getPage();

    boolean isOwner = page.getOwner().getId().equals(userId);
    boolean isCommentCreator = comment.getCreatedBy().getId().equals(userId);

    if (!(isOwner || isCommentCreator)) {
        throw new ForbiddenException("Only comment creator or page owner can delete");
    }

    commentRepository.delete(comment);
}


    private CommentDto mapToDto(Comment comment) {
        CommentDto.CommentDtoBuilder builder = CommentDto.builder()
                .id(comment.getId())
                .pageId(comment.getPage().getId())
                .content(comment.getContent())
                .selectedText(comment.getSelectedText())
                .startOffset(comment.getStartOffset())
                .endOffset(comment.getEndOffset())
                .createdById(comment.getCreatedBy().getId())
                .createdByName(comment.getCreatedBy().getFullName() != null ? 
                        comment.getCreatedBy().getFullName() : comment.getCreatedBy().getUsername())
                .resolved(comment.getResolved())
                .resolvedAt(comment.getResolvedAt())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt());
        
        if (comment.getResolvedBy() != null) {
            builder.resolvedById(comment.getResolvedBy().getId());
        }
        
        return builder.build();
    }
}
