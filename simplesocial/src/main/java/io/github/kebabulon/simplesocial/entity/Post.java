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

    @Column(name = "draft", nullable = false, columnDefinition = "boolean default false")
    private boolean draft;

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

    public static Post create(User user, String title,String content){
        Objects.requireNonNull(user);
        Objects.requireNonNull(title);
        Objects.requireNonNull(content);

        return Post.builder()
            .user(user)
            .title(title)
            .content(content)
            .build();
    }

    public static Post createDraft(User user, String title, String content) {
        Post post = create(user, Objects.requireNonNullElse(title, ""), Objects.requireNonNullElse(content, ""));
        post.draft = true;
        return post;
    }

    public void publish() {
        this.draft = false;
    }

    public void addToFavorites(User user) {
        favoritedBy.add(user);
    }

    public void removeFromFavorites(User user) {
        favoritedBy.remove(user);
    }

    public void update(String title, String content) {
        this.title = Objects.requireNonNull(title);
        this.content = Objects.requireNonNull(content);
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
