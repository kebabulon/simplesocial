package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface TagRepository extends JpaRepository<Tag, Long> {
    List<Tag> findAllByNameIn(Collection<String> names);

    @Modifying
    @Query(value = """
        INSERT INTO tags (name)
        VALUES (:name)
        ON CONFLICT (name) DO NOTHING
        """, nativeQuery = true)
    void upsertByName(String name);
}
