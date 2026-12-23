package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    Page<Comment> findAllByPost_IdOrderByCreatedAtDescIdDesc(
            Long postId,
            Pageable page
    );

    @Modifying
    @Query("delete from Comment c where c.post.id = :postId")
    void deleteByPostId(long postId);
}
