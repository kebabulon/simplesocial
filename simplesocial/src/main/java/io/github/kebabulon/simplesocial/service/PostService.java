package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.dto.UserResponse;
import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.PostStatus;
import io.github.kebabulon.simplesocial.entity.PostVisibility;
import io.github.kebabulon.simplesocial.entity.Tag;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.mapper.PostMapper;
import io.github.kebabulon.simplesocial.repository.FavoriteFolderRepository;
import io.github.kebabulon.simplesocial.repository.PostRepository;
import io.github.kebabulon.simplesocial.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class PostService {
    private final PostRepository postRepository;
    private final UserService userService;
    private final TagRepository tagRepository;
    private final PostMapper postMapper;
    private final FavoriteFolderRepository folderRepository;

    @Transactional
    public PostResponse createPost(long userId, String title, String content,
            List<String> tagNames, PostVisibility visibility) {
        User user = userService.getUser(userId);
        Post post = Post.create(user, title, content);
        return savePost(post, tagNames, visibility);
    }

    @Transactional
    public PostResponse createDraft(long userId, String title, String content,
            List<String> tagNames, PostVisibility visibility) {
        User user = userService.getUser(userId);
        return savePost(Post.createDraft(user, title, content), tagNames, visibility);
    }

    private PostResponse savePost(Post post, List<String> tagNames, PostVisibility visibility) {
        if (visibility != null) {
            post.changeVisibility(visibility);
        }
        if (tagNames != null) {
            post.replaceTags(resolveTags(tagNames));
        }

        Post savedPost = postRepository.save(post);
        return postMapper.toResponse(savedPost);
    }

    private Post getVisiblePost(long postId, long currentUserId) {
        return postRepository.findVisiblePost(postId, currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private Post getPublishedPost(long postId, long currentUserId) {
        return requirePublished(getVisiblePost(postId, currentUserId));
    }

    private Post getVisiblePostForUpdate(long postId, long currentUserId) {
        return postRepository.findVisiblePostForUpdate(postId, currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private Post requirePublished(Post post) {
        if (!post.isPublished()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found");
        }
        return post;
    }

    @Transactional(readOnly = true)
    public PostResponse getPostResponse(long postId, long currentUserId) {
        return postMapper.toResponse(getVisiblePost(postId, currentUserId));
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getDrafts(long userId, Pageable pageable) {
        return getOwnPosts(userId, PostStatus.DRAFT, pageable);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getArchivedPosts(long userId, Pageable pageable) {
        return getOwnPosts(userId, PostStatus.ARCHIVED, pageable);
    }

    private Page<PostResponse> getOwnPosts(long userId, PostStatus status, Pageable pageable) {
        return postRepository.findAllByUserIdAndStatusOrderByUpdatedAtDescIdDesc(userId, status, pageable)
                .map(postMapper::toResponse);
    }

    private Post getOwnedPost(long postId, long currentUserId) {
        Post post = getVisiblePost(postId, currentUserId);
        if (post.getUser().getId() != currentUserId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your post");
        }
        return post;
    }

    @Transactional
    public PostResponse publishDraft(long postId, long currentUserId) {
        Post post = getOwnedPost(postId, currentUserId);
        post.publish();
        postRepository.flush();
        return postMapper.toResponse(post);
    }

    @Transactional
    public void archivePost(long postId, long currentUserId) {
        getOwnedPost(postId, currentUserId).archive();
    }

    @Transactional
    public void restorePost(long postId, long currentUserId) {
        getOwnedPost(postId, currentUserId).restore();
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getFeed(long viewerId, String tag, String query, Pageable pageable) {
        String tagName = tag == null ? null : normalizeTagName(tag);
        String title = query == null || query.isBlank() ? null : query.strip();

        return postRepository.getFeed(viewerId, tagName, title, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getFollowingFeed(long userId, Pageable pageable) {
        return postRepository.getFollowingFeed(userId, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getUserPosts(long userId, long viewerId, Pageable pageable) {
        return postRepository.getUserPosts(userId, viewerId, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getLikedPosts(long userId, Pageable pageable) {
        return postRepository.getLikedPosts(userId, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional
    public PostResponse updatePost(
            long postId, long requesterId, String title, String content,
            List<String> tagNames, PostVisibility visibility) {
        Post post = getOwnedPost(postId, requesterId);
        if (tagNames != null) {
            post.replaceTags(resolveTags(tagNames));
        }
        if (visibility != null) {
            post.changeVisibility(visibility);
        }
        post.update(title, content);

        postRepository.flush();
        return postMapper.toResponse(post);
    }

    @Transactional
    public void deletePost(long postId, long requesterId) {
        Post post = getVisiblePostForUpdate(postId, requesterId);
        boolean isAuthor = post.getUser().getId() == requesterId;
        if (!isAuthor && !userService.getUser(requesterId).isPoweruser()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed");
        }
        postRepository.deleteLikes(postId);
        folderRepository.removePostFromAllFolders(postId);
        postRepository.delete(post);
    }

    @Transactional
    public void like(long postId, long currentUserId) {
        Post post = getPublishedPost(postId, currentUserId);
        User currentUser = userService.getUser(currentUserId);
        currentUser.like(post);
    }

    @Transactional
    public void unlike(long postId, long currentUserId) {
        Post post = getPublishedPost(postId, currentUserId);
        User currentUser = userService.getUser(currentUserId);
        currentUser.unlike(post);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getPostLikes(long postId, long currentUserId) {
        return getPublishedPost(postId, currentUserId).getLikedBy().stream()
                .map(user -> new UserResponse(user.getId(), user.getUsername()))
                .toList();
    }

    @Transactional
    public void addToFavorites(long postId, long currentUserId) {
        saveFavorite(postId, currentUserId);
    }

    Post saveFavorite(long postId, long currentUserId) {
        Post post = requirePublished(getVisiblePostForUpdate(postId, currentUserId));
        User currentUser = userService.getUser(currentUserId);
        post.addToFavorites(currentUser);
        return post;
    }

    @Transactional
    public void removeFromFavorites(long postId, long currentUserId) {
        Post post = requirePublished(getVisiblePostForUpdate(postId, currentUserId));
        User currentUser = userService.getUser(currentUserId);
        folderRepository.removePostFromUserFolders(postId, currentUserId);
        post.removeFromFavorites(currentUser);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getFavorites(long userId, Pageable pageable) {
        return postRepository.getFavorites(userId, pageable)
                .map(postMapper::toResponse);
    }

    private List<Tag> resolveTags(List<String> tagNames) {
        if (tagNames.isEmpty()) {
            return List.of();
        }

        Set<String> names = new TreeSet<>();
        for (String tagName : tagNames) {
            names.add(normalizeTagName(tagName));
        }

        List<Tag> existingTags = tagRepository.findAllByNameIn(names);
        if (existingTags.size() == names.size()) {
            return existingTags;
        }

        Set<String> missingNames = new TreeSet<>(names);
        for (Tag tag : existingTags) {
            missingNames.remove(tag.getName());
        }
        for (String missingName : missingNames) {
            tagRepository.upsertByName(missingName);
        }
        return tagRepository.findAllByNameIn(names);
    }

    private String normalizeTagName(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag name must not be blank");
        }

        String normalized = name.strip().toLowerCase(Locale.ROOT);
        if (normalized.length() > Tag.MAX_NAME_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag name is too long");
        }
        return normalized;
    }
}
