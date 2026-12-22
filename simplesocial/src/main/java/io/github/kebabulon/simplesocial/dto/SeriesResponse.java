package io.github.kebabulon.simplesocial.dto;

import java.time.OffsetDateTime;

public record SeriesResponse(
        long id,
        String title,
        String author,
        OffsetDateTime createdAt
) {
}
