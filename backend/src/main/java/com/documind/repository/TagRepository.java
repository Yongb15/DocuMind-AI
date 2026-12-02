package com.documind.repository;

import com.documind.domain.Tag;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<Tag, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Tag> findAllByOrderByNameAsc();
}
