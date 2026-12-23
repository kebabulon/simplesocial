package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.mapper.PostMapper;
import io.github.kebabulon.simplesocial.repository.CommentRepository;
import io.github.kebabulon.simplesocial.repository.PostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostServiceTest {
    private final PostRepository posts = mock(PostRepository.class);
    private final UserService users = mock(UserService.class);
    private final PostService service = new PostService(
            posts, users, mock(TagService.class), Mappers.getMapper(PostMapper.class));
    private final PostRemovalService removal = new PostRemovalService(
            service, mock(FavoriteFolderService.class), mock(CommentRepository.class));
    private final User author = new User("author", "password");
    private final User reader = new User("reader", "password");
    private final Post post = Post.create(author, "Title", "Text");

    @BeforeEach
    void setIds() {
        ReflectionTestUtils.setField(author, "id", 1L);
        ReflectionTestUtils.setField(reader, "id", 2L);
        ReflectionTestUtils.setField(post, "id", 10L);
    }

    @Test
    void createsPostWithAuthorTitleAndText() {
        when(users.getUser(1L)).thenReturn(author);
        when(posts.save(any(Post.class))).thenAnswer(call -> {
            Post saved = call.getArgument(0);
            assertSame(author, saved.getUser());
            assertEquals("New title", saved.getTitle());
            assertEquals("New text", saved.getContent());
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });

        PostResponse result = service.createPost(1L, "New title", "New text", null, null);

        verify(posts).save(any(Post.class));
        assertEquals(11L, result.id());
        assertEquals(1L, result.userId());
        assertEquals("New title", result.title());
        assertEquals("New text", result.content());
    }

    @Test
    void returnsExistingPost() {
        when(posts.findVisiblePost(10L, 2L)).thenReturn(Optional.of(post));

        PostResponse result = service.getPostResponse(10L, 2L);

        assertEquals(10L, result.id());
        assertEquals(1L, result.userId());
        assertEquals("Title", result.title());
        assertEquals("Text", result.content());
    }

    @Test
    void returns404WhenPostIsMissing() {
        when(posts.findVisiblePost(10L, 2L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.getPostResponse(10L, 2L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void authorCanUpdatePost() {
        when(posts.findVisiblePost(10L, 1L)).thenReturn(Optional.of(post));

        PostResponse result = service.updatePost(10L, 1L, "Edited title", "Edited text", null, null);

        assertEquals("Edited title", post.getTitle());
        assertEquals("Edited text", post.getContent());
        assertEquals("Edited title", result.title());
        assertEquals("Edited text", result.content());
    }

    @Test
    void anotherUserCannotUpdatePost() {
        when(posts.findVisiblePost(10L, 2L)).thenReturn(Optional.of(post));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updatePost(10L, 2L, "Edited title", "Edited text", null, null));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        assertEquals("Title", post.getTitle());
        assertEquals("Text", post.getContent());
    }

    @Test
    void authorCanDeletePost() {
        when(posts.findVisiblePostForUpdate(10L, 1L)).thenReturn(Optional.of(post));

        removal.deletePost(10L, 1L);

        verify(posts).delete(post);
    }

    @Test
    void regularUserCannotDeleteAnotherUsersPost() {
        when(posts.findVisiblePostForUpdate(10L, 2L)).thenReturn(Optional.of(post));
        when(users.getUser(2L)).thenReturn(reader);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> removal.deletePost(10L, 2L));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(posts, never()).delete(any(Post.class));
    }

    @Test
    void likeIsAddedOnlyOnceAndCanBeRemoved() {
        when(posts.findVisiblePost(10L, 2L)).thenReturn(Optional.of(post));
        when(users.getUser(2L)).thenReturn(reader);

        service.like(10L, 2L);
        assertEquals(Set.of(post), reader.getLikedPosts());

        service.like(10L, 2L);
        assertEquals(Set.of(post), reader.getLikedPosts());

        service.unlike(10L, 2L);
        assertTrue(reader.getLikedPosts().isEmpty());
    }
}
