package com.finpilot.repository;

import com.finpilot.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("SELECT c FROM Category c WHERE c.user.id = :userId OR c.user IS NULL")
    Page<Category> findAllAccessible(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT c FROM Category c WHERE c.id = :id AND (c.user.id = :userId OR c.user IS NULL)")
    Optional<Category> findAccessibleById(@Param("id") Long id, @Param("userId") Long userId);

    @Query("SELECT c FROM Category c WHERE (c.user.id = :userId OR c.user IS NULL) AND LOWER(c.name) = LOWER(:name)")
    Optional<Category> findAccessibleByName(@Param("userId") Long userId, @Param("name") String name);

    Optional<Category> findByIdAndUserId(Long id, Long userId);
}
