package org.example.catbot2.repository;

import org.example.catbot2.model.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewEntityRepository extends JpaRepository<ReviewEntity, Long> {
}
