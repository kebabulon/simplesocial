package io.github.kebabulon.simplesocial.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "posts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class Post {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Size(max = 100)
    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Size(max = 500)
    @Column(name = "content", nullable = false, length = 500)
    private String content;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'PUBLISHED'")
    private PostStatus status = PostStatus.PUBLISHED;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'PUBLIC'")
    private PostVisibility visibility = PostVisibility.PUBLIC;

    @Column(name = "share_token", unique = true)
    private UUID shareToken;

    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "hidden_posts",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"post_id", "user_id"})
    )
    private Set<User> hiddenBy = new HashSet<>();

    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "post_favorites",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"post_id", "user_id"})
    )
    private Set<User> favoritedBy = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false,updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @Builder.Default
    @ManyToMany(mappedBy = "likedPosts")
    private Set<User> likedBy = new HashSet<>();

    @Builder.Default
    @BatchSize(size = 100)
    @ManyToMany
    @JoinTable(
            name = "post_tags",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id")
    )

    private Set<Tag> tags = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "series_id")
    private Series series;

    @Column(name = "series_position")
    private Integer seriesPosition;

    public static Post create(User user, String title, String content) {
        validateContent(title, content);
        return Post.builder()
                .user(Objects.requireNonNull(user))
                .title(title)
                .content(content)
                .build();
    }

    public static Post createDraft(User user, String title, String content) {
        return Post.builder()
                .user(Objects.requireNonNull(user))
                .title(Objects.requireNonNullElse(title, ""))
                .content(Objects.requireNonNullElse(content, ""))
                .status(PostStatus.DRAFT)
                .build();
    }

    public boolean isDraft() {
        return status == PostStatus.DRAFT;
    }

    public boolean isPublished() {
        return status == PostStatus.PUBLISHED;
    }

    public void changeVisibility(PostVisibility visibility) {
        this.visibility = Objects.requireNonNull(visibility);
        if (visibility != PostVisibility.UNLISTED) {
            shareToken = null;
        } else if (shareToken == null) {
            shareToken = UUID.randomUUID();
        }
    }

    public void hideFor(User user) {
        hiddenBy.add(user);
    }

    public void publish() {
        requireStatus(PostStatus.DRAFT);
        validateContent(title, content);
        status = PostStatus.PUBLISHED;
    }

    public void archive() {
        requireStatus(PostStatus.PUBLISHED);
        status = PostStatus.ARCHIVED;
    }

    public void restore() {
        requireStatus(PostStatus.ARCHIVED);
        status = PostStatus.PUBLISHED;
    }

    private void requireStatus(PostStatus expected) {
        if (status != expected) {
            throw new InvalidStatusException("Expected " + expected + ", got " + status);
        }
    }

    private static void validateContent(String title, String content) {
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            throw new InvalidContentException("Title and content are required");
        }
    }

    public static class InvalidStatusException extends IllegalStateException {
        public InvalidStatusException(String message) {
            super(message);
        }
    }

    public static class InvalidContentException extends IllegalArgumentException {
        public InvalidContentException(String message) {
            super(message);
        }
    }

    public void addToFavorites(User user) {
        favoritedBy.add(user);
    }

    public void removeFromFavorites(User user) {
        favoritedBy.remove(user);
    }

    public void update(String title, String content) {
        if (!isDraft()) {
            validateContent(title, content);
        }
        this.title = Objects.requireNonNullElse(title, this.title);
        this.content = Objects.requireNonNullElse(content, this.content);
    }

    public void replaceTags(Collection<Tag> tags) {
        this.tags.clear();
        this.tags.addAll(tags);
    }

    public void addToSeries(Series series, int position) {
        this.series = series;
        this.seriesPosition = position;
    }

    public void removeFromSeries() {
        this.series = null;
        this.seriesPosition = null;
    }
}
