package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.PostStatus;
import io.github.kebabulon.simplesocial.entity.PostVisibility;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    String FOLLOWING = """
            exists (select u.id from User u join u.following author
                    where u.id = :viewerId and author.id = p.user.id)
            """;

    String VISIBLE = """
            (p.user.id = :viewerId or (p.status = PUBLISHED and (
                p.visibility = PUBLIC or (p.visibility = FOLLOWERS and
            """ + FOLLOWING + ")))) ";

    String PUBLISHED = "p.status = PUBLISHED and p.visibility <> UNLISTED and " + VISIBLE;
    String FEED_FILTER = """
            not exists (select u.id from p.hiddenBy u where u.id = :viewerId)
            and not exists (
                select u.id from User u join u.mutedAuthors author
                where u.id = :viewerId and author.id = p.user.id
            )
            """;
    String NEWEST = " order by p.createdAt desc, p.id desc";

    @EntityGraph(attributePaths = {"user", "tags"})
    @Query("select p from Post p where p.id = :postId and " + VISIBLE)
    Optional<Post> findVisiblePost(long postId, long viewerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Post p where p.id = :postId and " + VISIBLE)
    Optional<Post> findVisiblePostForUpdate(long postId, long viewerId);

    @EntityGraph(attributePaths = {"user", "tags"})
    Optional<Post> findByShareTokenAndStatusAndVisibility(
            UUID token, PostStatus status, PostVisibility visibility);

    @EntityGraph(attributePaths = "user")
    @Query("select p from Post p where " + PUBLISHED + """
            and (:tag is null or exists (select t.id from p.tags t where t.name = :tag))
            and (:title is null or locate(lower(:title), lower(p.title)) > 0)
            and (:title is not null or (
            """ + FEED_FILTER + "))" + NEWEST)
    Page<Post> getFeed(long viewerId, String tag, String title, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    @Query("select p from Post p where " + PUBLISHED + "and " + FOLLOWING + " and " + FEED_FILTER + NEWEST)
    Page<Post> getFollowingFeed(long viewerId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    @Query("select p from Post p join p.hiddenBy u where u.id = :viewerId and " + PUBLISHED + NEWEST)
    Page<Post> getHiddenPosts(long viewerId, Pageable pageable);

    @Modifying
    @Query(value = "delete from hidden_posts where post_id = :postId and user_id = :userId", nativeQuery = true)
    void removeHiddenPost(long postId, long userId);

    @EntityGraph(attributePaths = "user")
    @Query("select p from Post p where p.user.id = :authorId and " + PUBLISHED + NEWEST)
    Page<Post> getUserPosts(long authorId, long viewerId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    @Query("select p from Post p join p.likedBy u where u.id = :viewerId and " + PUBLISHED + NEWEST)
    Page<Post> getLikedPosts(long viewerId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    @Query("select p from Post p join p.favoritedBy u where u.id = :viewerId and " + PUBLISHED + NEWEST)
    Page<Post> getFavorites(long viewerId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    @Query("select p from Post p where " + PUBLISHED + """
            and exists (select f.id from FavoriteFolder f join f.posts saved
                        where f.id = :folderId and f.user.id = :viewerId and saved.id = p.id)
            """ + NEWEST)
    Page<Post> getFolderPosts(long folderId, long viewerId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByUserIdAndStatusOrderByUpdatedAtDescIdDesc(
            long userId, PostStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByUserIdAndStatusAndVisibilityOrderByUpdatedAtDescIdDesc(
            long userId, PostStatus status, PostVisibility visibility, Pageable pageable);

    @Modifying
    @Query(value = "delete from post_likes where post_id = :postId", nativeQuery = true)
    void deleteLikes(long postId);

    boolean existsBySeries_IdAndSeriesPositionAndIdNot(long seriesId, int seriesPosition, long postId);

    @Query("select p from Post p where p.series.id = :seriesId and " + PUBLISHED + "order by p.seriesPosition")
    List<Post> getSeriesPosts(long seriesId, long viewerId);
}
