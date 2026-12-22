package io.github.kebabulon.simplesocial.controller;
import io.github.kebabulon.simplesocial.dto.UserResponse;
import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.User;
import lombok.RequiredArgsConstructor;
import io.github.kebabulon.simplesocial.dto.PostRequest;
import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.dto.DraftRequest;
import io.github.kebabulon.simplesocial.service.PostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/posts")
public class PostController {

    private static final int MAX_PAGE_SIZE = 100;

    private final PostService postService;


    @PostMapping
    public ResponseEntity<PostResponse> createPost(
            @Valid @RequestBody PostRequest request,
            @AuthenticationPrincipal User currentUser) {
        PostResponse response = postService.createPost(
                currentUser.getId(), request.title(), request.content(), request.tags(), request.visibility());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/drafts")
    public ResponseEntity<PostResponse> createDraft(
            @Valid @RequestBody DraftRequest request,
            @AuthenticationPrincipal User currentUser) {
        PostResponse response = postService.createDraft(
                currentUser.getId(), request.title(), request.content(), request.tags(), request.visibility());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}/publish")
    public ResponseEntity<PostResponse> publishDraft(
            @PathVariable long id,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(postService.publishDraft(id, currentUser.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> getPost(
            @PathVariable long id,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(postService.getPostResponse(id, currentUser.getId()));
    }

    @GetMapping
    public ResponseEntity<PagedModel<PostResponse>> getGlobalFeed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String q,
            @AuthenticationPrincipal User currentUser) {
        Page<PostResponse> posts = postService.getFeed(currentUser.getId(), tag, q, pageOf(page, size));
        return ResponseEntity.ok(new PagedModel<>(posts));
    }

    @GetMapping("/feed")
    public ResponseEntity<PagedModel<PostResponse>> getFollowingFeed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User currentUser) {
        Page<PostResponse> posts = postService.getFollowingFeed(currentUser.getId(), pageOf(page, size));
        return ResponseEntity.ok(new PagedModel<>(posts));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<PagedModel<PostResponse>> getUserPosts(
            @PathVariable long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User currentUser) {
        Page<PostResponse> posts = postService.getUserPosts(userId, currentUser.getId(), pageOf(page, size));
        return ResponseEntity.ok(new PagedModel<>(posts));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PostResponse> updatePost(
            @PathVariable long id,
            @Valid @RequestBody DraftRequest request,
            @AuthenticationPrincipal User currentUser) {
        PostResponse response = postService.updatePost(
                id, currentUser.getId(), request.title(), request.content(), request.tags(), request.visibility());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/like")
    public ResponseEntity<Void> like(
            @PathVariable("id") long postId,
            @AuthenticationPrincipal User currentUser) {

        postService.like(postId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/like")
    public ResponseEntity<Void> unlike(
            @PathVariable("id") long postId,
            @AuthenticationPrincipal User currentUser) {
        postService.unlike(postId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/likes")
    public List<UserResponse> getPostLikes(
            @PathVariable("id") long postId,
            @AuthenticationPrincipal User currentUser) {
        return postService.getPostLikes(postId, currentUser.getId());
    }

    @GetMapping("/liked")
    public ResponseEntity<PagedModel<PostResponse>> getLikedPosts(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<PostResponse> posts = postService.getLikedPosts(currentUser.getId(), pageOf(page, size));
        return ResponseEntity.ok(new PagedModel<>(posts));
    }

    @GetMapping("/drafts")
    public ResponseEntity<PagedModel<PostResponse>> getDrafts(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<PostResponse> posts = postService.getDrafts(currentUser.getId(), pageOf(page, size));
        return ResponseEntity.ok(new PagedModel<>(posts));
    }

    @GetMapping("/favorites")
    public ResponseEntity<PagedModel<PostResponse>> getFavorites(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<PostResponse> posts = postService.getFavorites(currentUser.getId(), pageOf(page, size));
        return ResponseEntity.ok(new PagedModel<>(posts));
    }

    @PutMapping("/{id}/favorite")
    public ResponseEntity<Void> addToFavorites(
            @PathVariable("id") long postId,
            @AuthenticationPrincipal User currentUser) {
        postService.addToFavorites(postId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/favorite")
    public ResponseEntity<Void> removeFromFavorites(
            @PathVariable("id") long postId,
            @AuthenticationPrincipal User currentUser) {
        postService.removeFromFavorites(postId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/archive")
    public ResponseEntity<PagedModel<PostResponse>> getArchivedPosts(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<PostResponse> posts = postService.getArchivedPosts(currentUser.getId(), pageOf(page, size));
        return ResponseEntity.ok(new PagedModel<>(posts));
    }

    @PutMapping("/{id}/archive")
    public ResponseEntity<Void> archivePost(
            @PathVariable long id,
            @AuthenticationPrincipal User currentUser) {
        postService.archivePost(id, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/restore")
    public ResponseEntity<Void> restorePost(
            @PathVariable long id,
            @AuthenticationPrincipal User currentUser) {
        postService.restorePost(id, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable long id, @AuthenticationPrincipal User currentUser) {
        postService.deletePost(id, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(Post.InvalidStatusException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void invalidStatus() {
    }

    @ExceptionHandler(Post.InvalidContentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidContent() {
    }

    private PageRequest pageOf(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
    }

}
