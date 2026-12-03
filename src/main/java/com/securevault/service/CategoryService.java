package com.securevault.service;

import com.securevault.dto.CategoryRequest;
import com.securevault.dto.CategoryResponse;
import com.securevault.entity.Category;
import com.securevault.entity.User;
import com.securevault.repository.CategoryRepository;
import com.securevault.repository.UserRepository;
import com.securevault.util.InputSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Transactional
    public CategoryResponse createCategory(
            CategoryRequest request,
            Long userId) {

        User user = userRepository.getReferenceById(userId);
        String sanitizedName =
                InputSanitizer.sanitize(request.getName());

        Category parentCategory = null;

        if (request.getParentCategoryId() != null) {
            parentCategory = categoryRepository
                    .findById(request.getParentCategoryId())
                    .orElseThrow(() ->
                            new RuntimeException("Parent category not found"));

            if (!parentCategory.getUser().getId().equals(userId)) {
                throw new RuntimeException(
                        "You cannot use another user's category");
            }

            if (categoryRepository
                    .existsByNameAndUserIdAndParentCategory_Id(
                            sanitizedName,
                            userId,
                            parentCategory.getId())) {
                throw new RuntimeException(
                        "Category already exists");
            }

        } else {
            if (categoryRepository
                    .existsByNameAndUserId(
                            sanitizedName,
                            userId)) {
                throw new RuntimeException(
                        "Category already exists");
            }
        }


        Category category = new Category();
        category.setName(sanitizedName);
        category.setUser(user);
        category.setParentCategory(parentCategory);

        Category savedCategory =
                categoryRepository.save(category);

        return mapToResponse(savedCategory);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories(Long userId) {

        return categoryRepository.findByUserId(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private CategoryResponse mapToResponse(Category category) {

        CategoryResponse response = new CategoryResponse();

        response.setId(category.getId());
        response.setName(category.getName());
        response.setCreatedAt(category.getCreatedAt());

        if (category.getParentCategory() != null) {
            response.setParentCategoryId(
                    category.getParentCategory().getId());
        }

        return response;
    }
}