package io.github.kebabulon.simplesocial.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

public record DraftRequest(
        @Size(max = 100)
        String title,
        @Size(max = 500)
        String content,
        List<String> tags
) {
}
