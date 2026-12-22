package io.github.kebabulon.simplesocial.dto;

public record UserResponse(
        long id,
        String username,
        String displayName,
        String bio
) {
    public UserResponse(long id, String username) {
        this(id, username, null, null);
    }
}