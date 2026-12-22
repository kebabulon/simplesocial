package io.github.kebabulon.simplesocial.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 60)
        String displayName,
        @Size(max = 500)
        String bio
) {
}