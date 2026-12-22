package io.github.kebabulon.simplesocial.controller;

import io.github.kebabulon.simplesocial.dto.UpdateProfileRequest;
import io.github.kebabulon.simplesocial.dto.UserResponse;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;

    @GetMapping("/{id}")
    public UserResponse getProfile(@PathVariable("id") long userId) {
        return userService.getProfile(userId);
    }

    @PutMapping("/me/profile")
    public ResponseEntity<UserResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal User currentUser) {
        UserResponse response = userService.updateProfile(currentUser.getId(), request);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/follow")
    public ResponseEntity<Void> follow(
            @PathVariable("id") long targetUserId,
            @AuthenticationPrincipal User currentUser) {
        userService.follow(targetUserId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/followers")
    public List<UserResponse> getFollowers(@PathVariable("id") long userId) {
        return userService.getFollowers(userId);
    }


    @GetMapping("/{id}/following")
    public List<UserResponse> getFollowing(@PathVariable("id") long userId) {
        return userService.getFollowing(userId);
    }

    @DeleteMapping("/{id}/unfollow")
    public ResponseEntity<Void> unfollow(
            @PathVariable("id") long targetUserId,
            @AuthenticationPrincipal User currentUser) {
        userService.unfollow(targetUserId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/muted")
    public List<UserResponse> getMutedAuthors(@AuthenticationPrincipal User currentUser) {
        return userService.getMutedAuthors(currentUser.getId());
    }

    @PutMapping("/{id}/mute")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void muteAuthor(@PathVariable long id, @AuthenticationPrincipal User currentUser) {
        userService.muteAuthor(id, currentUser.getId());
    }

    @DeleteMapping("/{id}/mute")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unmuteAuthor(@PathVariable long id, @AuthenticationPrincipal User currentUser) {
        userService.unmuteAuthor(id, currentUser.getId());
    }

}
