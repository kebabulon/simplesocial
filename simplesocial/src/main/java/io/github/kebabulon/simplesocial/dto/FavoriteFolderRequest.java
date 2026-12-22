package io.github.kebabulon.simplesocial.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FavoriteFolderRequest(@NotBlank @Size(max = 50) String name) {
}
