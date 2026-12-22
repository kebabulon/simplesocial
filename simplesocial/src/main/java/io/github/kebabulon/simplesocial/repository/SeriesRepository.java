package io.github.kebabulon.simplesocial.repository;

import io.github.kebabulon.simplesocial.entity.Series;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeriesRepository extends JpaRepository<Series,Long> {
    List<Series> findAllByAuthor_IdOrderByCreatedAtDescIdDesc(long authorId);
}
