package io.github.kebabulon.simplesocial.dto;

import io.github.kebabulon.simplesocial.entity.Post;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SeriesRequest(
        @NotBlank
        @Size(max = 100)
        String title
) {
}
