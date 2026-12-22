package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.FavoriteFolder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface FavoriteFolderRepository extends JpaRepository<FavoriteFolder, Long> {

    List<FavoriteFolder> findAllByUser_IdOrderByNameAsc(long userId);

    boolean existsByIdAndUser_Id(long id, long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FavoriteFolder> findByIdAndUser_Id(long id, long userId);

    @Modifying
    @Query(value = """
            delete from favorite_folder_posts
            where post_id = :postId and folder_id in (
                select id from favorite_folders where user_id = :userId
            )
            """, nativeQuery = true)
    void removePostFromUserFolders(long postId, long userId);

    @Modifying
    @Query(value = "delete from favorite_folder_posts where post_id = :postId", nativeQuery = true)
    void removePostFromAllFolders(long postId);
}
