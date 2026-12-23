package io.github.kebabulon.simplesocial;

import io.github.kebabulon.simplesocial.dto.AuthRequest;
import io.github.kebabulon.simplesocial.dto.AuthResponse;
import io.github.kebabulon.simplesocial.dto.CommentResponse;
import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.dto.UserResponse;
import io.github.kebabulon.simplesocial.repository.CommentRepository;
import io.github.kebabulon.simplesocial.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class PostHttpTest {
    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UserRepository users;

    @Autowired
    private CommentRepository comments;

    private RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://127.0.0.1:" + port + "/api/v1");
    }

    @Test
    void createsReadsUpdatesAndDeletesPost() {
        Account author = register("crud-author");
        PostResponse created = createPost(author, "First title", "First text");
        assertEquals(author.id(), created.userId());
        assertEquals("First title", created.title());
        assertEquals("First text", created.content());
        assertEquals(created, readPost(author, created.id()));

        ResponseEntity<PostResponse> updated = author.http().put().uri("/posts/{id}", created.id())
                .body(Map.of("userId", author.id(), "title", "New title", "content", "New text"))
                .retrieve().toEntity(PostResponse.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertEquals("New text", updated.getBody().content());

        PostResponse saved = readPost(author, created.id());
        assertEquals("New title", saved.title());
        assertEquals("New text", saved.content());

        assertEquals(HttpStatus.NO_CONTENT, author.http().delete()
                .uri("/posts/{id}?userId={userId}", created.id(), author.id())
                .retrieve().toBodilessEntity().getStatusCode());
        assertThrows(HttpClientErrorException.NotFound.class, () -> readPost(author, created.id()));
    }

    @Test
    void followingFeedShowsOnlyFollowedAuthors() {
        Account author = register("feed-author");
        Account otherAuthor = register("feed-other-author");
        Account reader = register("feed-reader");
        PostResponse followedPost = createPost(author, "Followed post", "First text");
        createPost(otherAuthor, "Other post", "Other text");

        assertEquals(HttpStatus.NO_CONTENT, reader.http().put().uri("/users/{id}/follow", author.id())
                .retrieve().toBodilessEntity().getStatusCode());
        assertEquals(List.of(followedPost), getPage(reader, "/posts/feed").content());

        assertEquals(HttpStatus.NO_CONTENT, reader.http().delete().uri("/users/{id}/unfollow", author.id())
                .retrieve().toBodilessEntity().getStatusCode());
        assertTrue(getPage(reader, "/posts/feed").content().isEmpty());
    }

    @Test
    void likeAppearsInBothListsAndCanBeRemoved() {
        Account author = register("like-author");
        Account reader = register("like-reader");
        PostResponse post = createPost(author, "Liked post", "Text");

        assertEquals(HttpStatus.NO_CONTENT, reader.http().put().uri("/posts/{id}/like", post.id())
                .retrieve().toBodilessEntity().getStatusCode());
        assertArrayEquals(new UserResponse[]{new UserResponse(reader.id(), "like-reader")},
                readLikes(reader, post.id()));
        assertEquals(List.of(post), getPage(reader, "/posts/liked").content());

        assertEquals(HttpStatus.NO_CONTENT, reader.http().delete().uri("/posts/{id}/like", post.id())
                .retrieve().toBodilessEntity().getStatusCode());
        assertArrayEquals(new UserResponse[0], readLikes(reader, post.id()));
        assertTrue(getPage(reader, "/posts/liked").content().isEmpty());
    }

    @Test
    void normalizesTagsAndKeepsThemWhenEditOmitsTags() {
        Account author = register("tag-author");
        createPost(author, "Post without tags", "Other text");
        ResponseEntity<PostResponse> created = author.http().post().uri("/posts")
                .body(Map.of("userId", author.id(), "title", "Tagged post", "content", "First text",
                        "tags", List.of("Java", " java ")))
                .retrieve().toEntity(PostResponse.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals(List.of("java"), created.getBody().tags());
        long id = created.getBody().id();

        ResponseEntity<PostResponse> updated = author.http().put().uri("/posts/{id}", id)
                .body(Map.of("userId", author.id(), "title", "Tagged post", "content", "New text"))
                .retrieve().toEntity(PostResponse.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertEquals(List.of("java"), updated.getBody().tags());

        PostResponse saved = readPost(author, id);
        assertEquals("New text", saved.content());
        assertEquals(List.of("java"), saved.tags());
        PostPage filtered = getPage(author, "/posts?tag=java");
        assertEquals(List.of(saved), filtered.content());
        assertEquals(1L, filtered.page().totalElements());
        assertTrue(getPage(author, "/posts").content().contains(saved));
        assertEquals(List.of(saved), getPage(author, "/posts?q=TAGGED").content());
    }

    @Test
    void createsListsAndDeletesCommentsWithBoundedPagination() {
        Account author = register("comment-author");
        PostResponse post = createPost(author, "Post with comments", "Text");
        String path = "/posts/" + post.id() + "/comments";

        ResponseEntity<CommentResponse> created = author.http().post().uri(path)
                .body(Map.of("content", "First comment"))
                .retrieve().toEntity(CommentResponse.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        CommentResponse comment = created.getBody();
        assertEquals(post.id(), comment.postId());
        assertEquals(author.id(), comment.userId());
        assertEquals("First comment", comment.content());

        CommentPage firstPage = getCommentPage(author, path + "?page=-1&size=0");
        assertEquals(0, firstPage.number());
        assertEquals(1, firstPage.size());
        assertEquals(List.of(comment), firstPage.content());
        assertEquals(100, getCommentPage(author, path + "?size=101").size());

        assertEquals(HttpStatus.NO_CONTENT, author.http().delete().uri(path + "/{id}", comment.id())
                .retrieve().toBodilessEntity().getStatusCode());
        assertTrue(getCommentPage(author, path).content().isEmpty());
    }

    @Test
    void deniesReadingAndCreatingCommentsOnAnotherUsersPrivatePost() {
        Account author = register("private-comment-author");
        Account reader = register("private-comment-reader");
        PostResponse post = author.http().post().uri("/posts")
                .body(Map.of("title", "Private post", "content", "Text", "visibility", "PRIVATE"))
                .retrieve().body(PostResponse.class);
        String path = "/posts/" + post.id() + "/comments";

        assertTrue(getCommentPage(author, path).content().isEmpty());
        assertThrows(HttpClientErrorException.NotFound.class, () -> getCommentPage(reader, path));
        assertThrows(HttpClientErrorException.NotFound.class, () -> reader.http().post().uri(path)
                .body(Map.of("content", "Comment on a private post"))
                .retrieve().toBodilessEntity());
    }

    @Test
    void deletingPostAlsoDeletesItsComments() {
        Account author = register("commented-post-author");
        Account reader = register("commented-post-reader");
        PostResponse post = createPost(author, "Post to delete", "Text");
        CommentResponse comment = reader.http().post().uri("/posts/{id}/comments", post.id())
                .body(Map.of("content", "Comment by the reader"))
                .retrieve().body(CommentResponse.class);

        assertTrue(comments.existsById(comment.id()));
        assertEquals(HttpStatus.NO_CONTENT, author.http().delete().uri("/posts/{id}", post.id())
                .retrieve().toBodilessEntity().getStatusCode());
        assertFalse(comments.existsById(comment.id()));
        assertThrows(HttpClientErrorException.NotFound.class, () -> readPost(author, post.id()));
    }

    private CommentPage getCommentPage(Account reader, String path) {
        return reader.http().get().uri(path).retrieve().body(CommentPage.class);
    }

    private Account register(String username) {
        ResponseEntity<AuthResponse> response = http.post().uri("/auth/register")
                .body(new AuthRequest(username, "test-password"))
                .retrieve().toEntity(AuthResponse.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        String token = response.getBody().accessToken();
        long id = users.findByUsername(username).orElseThrow().getId();
        return new Account(id, http.mutate().defaultHeaders(headers -> headers.setBearerAuth(token)).build());
    }

    private PostResponse createPost(Account author, String title, String text) {
        ResponseEntity<PostResponse> response = author.http().post().uri("/posts")
                .body(Map.of("userId", author.id(), "title", title, "content", text))
                .retrieve().toEntity(PostResponse.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        return response.getBody();
    }

    private PostResponse readPost(Account reader, long id) {
        ResponseEntity<PostResponse> response = reader.http().get().uri("/posts/{id}", id)
                .retrieve().toEntity(PostResponse.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody();
    }

    private UserResponse[] readLikes(Account reader, long id) {
        ResponseEntity<UserResponse[]> response = reader.http().get().uri("/posts/{id}/likes", id)
                .retrieve().toEntity(UserResponse[].class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody();
    }

    private PostPage getPage(Account reader, String path) {
        ResponseEntity<PostPage> response = reader.http().get().uri(path)
                .retrieve().toEntity(PostPage.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody();
    }

    private record Account(long id, RestClient http) {}

    private record PostPage(List<PostResponse> content, PageInfo page) {}
    private record CommentPage(List<CommentResponse> content, int size, int number) {}

    private record PageInfo(int size, int number, long totalElements, int totalPages) {}
}
