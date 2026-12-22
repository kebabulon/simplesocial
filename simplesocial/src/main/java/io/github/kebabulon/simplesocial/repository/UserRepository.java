package io.github.kebabulon.simplesocial.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import io.github.kebabulon.simplesocial.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository 
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findById(long id);
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :userId")
    Optional<User> findForUpdate(long userId);

    @Query("select author from User u join u.mutedAuthors author where u.id = :userId order by author.username")
    List<User> findMutedAuthors(long userId);

    @Query("select u from User u")
    Page<User> listAll(Pageable page);
}
