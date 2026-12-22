package io.github.kebabulon.simplesocial.dto;

import java.time.OffsetDateTime;

public record CommentResponse(
        long id,
        long postId,
        long userId,
        String username,
        String content,
        OffsetDateTime createdAt
) {
}