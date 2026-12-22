package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface TagRepository extends JpaRepository<Tag, Long> {
    List<Tag> findAllByNameIn(Collection<String> names);
}
