package com.securevault.service;

import com.securevault.dto.CategoryRequest;
import com.securevault.dto.CategoryResponse;
import com.securevault.entity.Category;
import com.securevault.entity.User;
import com.securevault.repository.CategoryRepository;
import com.securevault.repository.UserRepository;
import com.securevault.util.InputSanitizer;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final HttpServletRequest httpServletRequest;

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

        auditLogService.logEvent(
                user,
                "CATEGORY_CREATED",
                "Category created successfully",
                "CATEGORY",
                savedCategory.getId(),
                httpServletRequest.getRemoteAddr()
        );

        return mapToResponse(savedCategory);
    }

    @Transactional
    public List<CategoryResponse> getCategories(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        List<CategoryResponse> categories =
                categoryRepository.findByUserId(userId)
                        .stream()
                        .map(this::mapToResponse)
                        .toList();

        auditLogService.logEvent(
                user,
                "CATEGORIES_LISTED",
                "User accessed category list",
                "CATEGORY_COLLECTION",
                null,
                httpServletRequest.getRemoteAddr()
        );

        return categories;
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