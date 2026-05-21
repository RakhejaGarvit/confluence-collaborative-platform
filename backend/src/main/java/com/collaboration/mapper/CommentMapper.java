package com.collaboration.mapper;

import com.collaboration.dto.response.CommentResponse;
import com.collaboration.entity.Comment;
import org.springframework.stereotype.Component;

@Component
public class CommentMapper {

    public CommentResponse toResponse(Comment comment) {
        String createdByName = comment.getCreatedBy().getFullName() != null
                ? comment.getCreatedBy().getFullName()
                : comment.getCreatedBy().getUsername();

        CommentResponse.CommentResponseBuilder builder = CommentResponse.builder()
                .id(comment.getId())
                .documentId(comment.getDocument().getId())
                .content(comment.getContent())
                .selectedText(comment.getSelectedText())
                .startOffset(comment.getStartOffset())
                .endOffset(comment.getEndOffset())
                .createdById(comment.getCreatedBy().getId())
                .createdByName(createdByName)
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
