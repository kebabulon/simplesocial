package io.github.kebabulon.simplesocial.controller;

import io.github.kebabulon.simplesocial.dto.FavoriteFolderRequest;
import io.github.kebabulon.simplesocial.dto.FavoriteFolderResponse;
import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.service.FavoriteFolderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/folders")
public class FavoriteFolderController {

    private final FavoriteFolderService folderService;

    @GetMapping
    public List<FavoriteFolderResponse> getFolders(@AuthenticationPrincipal User currentUser) {
        return folderService.getFolders(currentUser.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FavoriteFolderResponse createFolder(
            @Valid @RequestBody FavoriteFolderRequest request,
            @AuthenticationPrincipal User currentUser) {
        return folderService.createFolder(request, currentUser.getId());
    }

    @PutMapping("/{id}")
    public FavoriteFolderResponse renameFolder(
            @PathVariable long id,
            @Valid @RequestBody FavoriteFolderRequest request,
            @AuthenticationPrincipal User currentUser) {
        return folderService.renameFolder(id, request, currentUser.getId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFolder(@PathVariable long id, @AuthenticationPrincipal User currentUser) {
        folderService.deleteFolder(id, currentUser.getId());
    }

    @GetMapping("/{id}/posts")
    public PagedModel<PostResponse> getPosts(
            @PathVariable long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User currentUser) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        return new PagedModel<>(folderService.getPosts(id, currentUser.getId(), pageable));
    }

    @PutMapping("/{id}/posts/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addPost(
            @PathVariable long id,
            @PathVariable long postId,
            @AuthenticationPrincipal User currentUser) {
        folderService.addPost(id, postId, currentUser.getId());
    }

    @DeleteMapping("/{id}/posts/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePost(
            @PathVariable long id,
            @PathVariable long postId,
            @AuthenticationPrincipal User currentUser) {
        folderService.removePost(id, postId, currentUser.getId());
    }
}
