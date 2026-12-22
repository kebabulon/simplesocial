package io.github.kebabulon.simplesocial.dto;
import io.github.kebabulon.simplesocial.entity.PostStatus;
import io.github.kebabulon.simplesocial.entity.PostVisibility;
import java.time.OffsetDateTime;
import java.util.List;

public record PostResponse(
        long id,
        long userId,
        String username,
        String title,
        String content,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<String> tags,
        boolean draft,
        PostStatus status,
        PostVisibility visibility) {
}

