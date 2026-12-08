package io.github.kebabulon.simplesocial;

import io.github.kebabulon.simplesocial.dto.AuthRequest;
import io.github.kebabulon.simplesocial.dto.AuthResponse;
import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.dto.UserResponse;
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

    private record PageInfo(int size, int number, long totalElements, int totalPages) {}
}
