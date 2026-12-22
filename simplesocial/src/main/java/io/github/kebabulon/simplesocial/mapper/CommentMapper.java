package io.github.kebabulon.simplesocial.mapper;

import io.github.kebabulon.simplesocial.dto.CommentResponse;
import io.github.kebabulon.simplesocial.entity.Comment;
import org.springframework.stereotype.Component;

@Component
public class CommentMapper {
    public CommentResponse toResponse(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getPost().getId(),
                comment.getUser().getId(),
                comment.getUser().getUsername(),
                comment.getContent(),
                comment.getCreatedAt()
        );
    }
}