package io.github.kebabulon.simplesocial.dto;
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
        boolean draft) {
}

