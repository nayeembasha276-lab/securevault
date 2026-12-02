package com.securevault.repository;

import com.securevault.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByUserId(Long userId);
    boolean existsByUserId(Long userId);

    boolean existsByNameAndUserId(String name, Long userId);

    List<Category> findByUserIdAndParentCategory_Id(
            Long userId,
            Long parentCategoryId
    );

    boolean existsByNameAndUserIdAndParentCategory_Id(
            String name,
            Long userId,
            Long parentCategoryId
    );
}