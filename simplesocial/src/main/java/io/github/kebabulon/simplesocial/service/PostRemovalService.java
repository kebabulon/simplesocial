package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PostRemovalService {
    private final PostService postService;
    private final FavoriteFolderService folderService;
    private final CommentRepository comments;

    @Transactional
    public void deletePost(long postId, long userId) {
        Post post = postService.getPostForDeletion(postId, userId);
        folderService.removePostFromAllFolders(postId);
        comments.deleteByPostId(postId);
        postService.deletePost(post);
    }

    @Transactional
    public void removeFromFavorites(long postId, long userId) {
        Post post = postService.getPublishedPostForUpdate(postId, userId);
        folderService.removePostFromUserFolders(postId, userId);
        postService.removeFromFavorites(post, userId);
    }
}
