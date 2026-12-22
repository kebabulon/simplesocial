package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.FavoriteFolder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface FavoriteFolderRepository extends JpaRepository<FavoriteFolder, Long> {

    List<FavoriteFolder> findAllByUser_IdOrderByNameAsc(long userId);

    boolean existsByIdAndUser_Id(long id, long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FavoriteFolder> findByIdAndUser_Id(long id, long userId);

    List<FavoriteFolder> findDistinctByUser_IdAndPosts_Id(long userId, long postId);

    List<FavoriteFolder> findDistinctByPosts_Id(long postId);
}
