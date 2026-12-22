package io.github.kebabulon.simplesocial.dto;

import io.github.kebabulon.simplesocial.entity.PostVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PostRequest(
        @NotBlank
        @Size(max = 100)
        String title,
        @NotBlank
        @Size(max = 500)
        String content,
        Long userId,
        List<String> tags,
        PostVisibility visibility) {
}
