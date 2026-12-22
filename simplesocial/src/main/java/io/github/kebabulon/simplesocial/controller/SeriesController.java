package io.github.kebabulon.simplesocial.controller;

import io.github.kebabulon.simplesocial.dto.SeriesDetailsResponse;
import io.github.kebabulon.simplesocial.dto.SeriesRequest;
import io.github.kebabulon.simplesocial.dto.SeriesResponse;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.service.SeriesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/series")
public class SeriesController {
    private final SeriesService seriesService;

    @PostMapping
    public ResponseEntity<SeriesResponse> createSeries(@Valid @RequestBody SeriesRequest request, @AuthenticationPrincipal User currentUser){
        SeriesResponse response = seriesService.createSeries(request, currentUser.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{seriesId}")
    public SeriesDetailsResponse getSeries(
            @PathVariable("seriesId") long seriesId,
            @AuthenticationPrincipal User currentUser) {
        return seriesService.getSeriesDetails(seriesId, currentUser.getId());
    }

    @GetMapping("/user/{authorId}")
    public List<SeriesResponse> getAuthorSeries(@PathVariable("authorId") long authorId) {
        return seriesService.getAuthorSeries(authorId);
    }

    @PutMapping("/{seriesId}/posts/{postId}")
    public ResponseEntity<Void> addPost(
            @PathVariable("seriesId") long seriesId,
            @PathVariable("postId") long postId,
            @RequestParam("position") int position,
            @AuthenticationPrincipal User currentUser) {
        seriesService.addPost(seriesId, postId, position, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{seriesId}/posts/{postId}")
    public ResponseEntity<Void> removePost(
            @PathVariable("seriesId") long seriesId,
            @PathVariable("postId") long postId,
            @AuthenticationPrincipal User currentUser) {
        seriesService.removePost(seriesId, postId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }
}
