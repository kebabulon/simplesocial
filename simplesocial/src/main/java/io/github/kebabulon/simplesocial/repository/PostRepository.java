package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    @Override
    @EntityGraph(attributePaths = {"user", "tags"})
    Optional<Post> findById(Long id);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseAndTags_NameOrderByCreatedAtDescIdDesc(String tagName, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseAndUser_IdInOrderByCreatedAtDesc(List<Long> authorIds, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseAndLikedBy_IdOrderByCreatedAtDescIdDesc(long userId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseAndUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftTrueAndUserIdOrderByUpdatedAtDescIdDesc(long userId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseAndFavoritedBy_IdOrderByCreatedAtDescIdDesc(long userId, Pageable pageable);

    boolean existsBySeries_IdAndSeriesPositionAndIdNot(long seriesId, int seriesPosition, long postId);

    List<Post> findAllByDraftFalseAndSeries_IdOrderBySeriesPositionAsc(long seriesId);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseAndTitleContainingIgnoreCaseOrderByCreatedAtDescIdDesc(String title, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllByDraftFalseAndTitleContainingIgnoreCaseAndTags_NameOrderByCreatedAtDescIdDesc(String title, String tagName, Pageable pageable);
}
