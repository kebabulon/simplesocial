package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.dto.UserResponse;
import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.Tag;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.mapper.PostMapper;
import io.github.kebabulon.simplesocial.repository.PostRepository;
import io.github.kebabulon.simplesocial.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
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

    @Transactional
    public PostResponse createPost(long userId, String title, String content, List<String> tagNames) {
        User user = userService.getUser(userId);
        Post post = Post.create(user, title, content);
        return savePost(post, tagNames);
    }

    @Transactional
    public PostResponse createDraft(long userId, String title, String content, List<String> tagNames) {
        User user = userService.getUser(userId);
        return savePost(Post.createDraft(user, title, content), tagNames);
    }

    private PostResponse savePost(Post post, List<String> tagNames) {
        if (tagNames != null) {
            post.replaceTags(resolveTags(tagNames));
        }

        Post savedPost = postRepository.save(post);
        return postMapper.toResponse(savedPost);
    }

    private Post getPost(long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private Post getVisiblePost(long postId, long currentUserId) {
        Post post = getPost(postId);
        if (post.isDraft() && post.getUser().getId() != currentUserId) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found");
        }
        return post;
    }

    private Post getPublishedPost(long postId) {
        Post post = getPost(postId);
        if (post.isDraft()) {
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
        return postRepository.findAllByDraftTrueAndUserIdOrderByUpdatedAtDescIdDesc(userId, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional
    public PostResponse publishDraft(long postId, long currentUserId) {
        Post post = getVisiblePost(postId, currentUserId);
        if (post.getUser().getId() != currentUserId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your post");
        }
        if (!post.isDraft()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Post is already published");
        }

        validatePublishedPost(post.getTitle(), post.getContent());
        post.publish();
        postRepository.flush();
        return postMapper.toResponse(post);
    }

    private void validatePublishedPost(String title, String content) {
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title and content are required");
        }
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getFeed(String tagName, Pageable pageable) {
        Page<Post> posts = tagName == null
                ? postRepository.findAllByDraftFalseOrderByCreatedAtDesc(pageable)
                : postRepository.findAllByDraftFalseAndTags_NameOrderByCreatedAtDescIdDesc(
                normalizeTagName(tagName), pageable);

        return posts.map(postMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getFollowingFeed(long userId, Pageable pageable) {
        User currentUser = userService.getUser(userId);
        List<Long> authorIds = new ArrayList<>();

        for (User author : currentUser.getFollowing()) {
            authorIds.add(author.getId());
        }

        if (authorIds.isEmpty()) {
            return Page.empty(pageable);
        }

        return postRepository.findAllByDraftFalseAndUser_IdInOrderByCreatedAtDesc(authorIds, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getUserPosts(long userId, Pageable pageable) {
        return postRepository.findAllByDraftFalseAndUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getLikedPosts(long userId, Pageable pageable) {
        return postRepository.findAllByDraftFalseAndLikedBy_IdOrderByCreatedAtDescIdDesc(userId, pageable)
                .map(postMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> searchPosts(String query, String tag, Pageable pageable) {
        String title = query.strip();

        Page<Post> posts = tag == null ? postRepository.findAllByDraftFalseAndTitleContainingIgnoreCaseOrderByCreatedAtDescIdDesc(title, pageable)
                : postRepository.findAllByDraftFalseAndTitleContainingIgnoreCaseAndTags_NameOrderByCreatedAtDescIdDesc(title, normalizeTagName(tag), pageable);

        return posts.map(postMapper::toResponse);
    }

    @Transactional
    public PostResponse updatePost(
            long postId, long requesterId, String title, String content, List<String> tagNames) {
        Post post = getVisiblePost(postId, requesterId);
        if (post.getUser().getId() != requesterId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your post");
        }
        if (tagNames != null) {
            post.replaceTags(resolveTags(tagNames));
        }
        if (post.isDraft()) {
            if (title == null) {
                title = post.getTitle();
            }
            if (content == null) {
                content = post.getContent();
            }
        } else {
            validatePublishedPost(title, content);
        }
        post.update(title, content);

        postRepository.flush();
        return postMapper.toResponse(post);
    }

    @Transactional
    public void deletePost(long postId, long requesterId) {
        Post post = getVisiblePost(postId, requesterId);
        boolean isAuthor = post.getUser().getId() == requesterId;
        if (!isAuthor && !userService.getUser(requesterId).isPoweruser()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed");
        }
        postRepository.delete(post);
    }

    @Transactional
    public void like(long postId, long currentUserId) {
        Post post = getPublishedPost(postId);
        User currentUser = userService.getUser(currentUserId);
        currentUser.like(post);
    }

    @Transactional
    public void unlike(long postId, long currentUserId) {
        Post post = getPublishedPost(postId);
        User currentUser = userService.getUser(currentUserId);
        currentUser.unlike(post);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getPostLikes(long postId) {
        return getPublishedPost(postId).getLikedBy().stream()
                .map(user -> new UserResponse(user.getId(), user.getUsername()))
                .toList();
    }

    @Transactional
    public void addToFavorites(long postId, long currentUserId) {
        Post post = getPublishedPost(postId);
        User currentUser = userService.getUser(currentUserId);
        post.addToFavorites(currentUser);
    }

    @Transactional
    public void removeFromFavorites(long postId, long currentUserId) {
        Post post = getPublishedPost(postId);
        User currentUser = userService.getUser(currentUserId);
        post.removeFromFavorites(currentUser);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getFavorites(long userId, Pageable pageable) {
        return postRepository.findAllByDraftFalseAndFavoritedBy_IdOrderByCreatedAtDescIdDesc(userId, pageable)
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
