package com.securevault.service;

import com.securevault.dto.CategoryRequest;
import com.securevault.dto.CategoryResponse;
import com.securevault.entity.Category;
import com.securevault.entity.User;
import com.securevault.repository.CategoryRepository;
import com.securevault.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    private static final String TEST_IP = "127.0.0.1";

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private HttpServletRequest httpServletRequest;

    private CategoryService categoryService;
    private User user;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(
                categoryRepository,
                userRepository,
                auditLogService,
                httpServletRequest
        );

        user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");

        lenient().when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
    }

    @Test
    void createCategory_successfullyCreatesTopLevelCategory() {
        CategoryRequest request = request("  Personal  ", null);

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.existsByNameAndUserId("Personal", 1L))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(10L);
            saved.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
            return saved;
        });

        CategoryResponse result = categoryService.createCategory(request, 1L);

        assertEquals(10L, result.getId());
        assertEquals("Personal", result.getName());
        assertNull(result.getParentCategoryId());

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());

        Category saved = captor.getValue();
        assertEquals("Personal", saved.getName());
        assertEquals(user, saved.getUser());
        assertNull(saved.getParentCategory());

        verify(auditLogService).logEvent(
                user,
                "CATEGORY_CREATED",
                "Category created successfully",
                "CATEGORY",
                10L,
                TEST_IP
        );
    }

    @Test
    void getCategories_listsCategoriesForAuthenticatedUser() {
        Category personal = category(20L, "Personal");
        Category parent = category(21L, "Work");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findByUserId(1L))
                .thenReturn(List.of(personal, parent));

        List<CategoryResponse> result = categoryService.getCategories(1L);

        assertEquals(2, result.size());
        assertEquals("Personal", result.getFirst().getName());
        assertEquals(20L, result.getFirst().getId());
        assertNull(result.getFirst().getParentCategoryId());
        assertEquals("Work", result.get(1).getName());

        verify(categoryRepository).findByUserId(1L);
        verify(auditLogService).logEvent(
                user,
                "CATEGORIES_LISTED",
                "User accessed category list",
                "CATEGORY_COLLECTION",
                null,
                TEST_IP
        );
    }

    @Test
    void createCategory_duplicateCategoryNameThrowsException() {
        CategoryRequest request = request("  Personal  ", null);

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.existsByNameAndUserId("Personal", 1L))
                .thenReturn(true);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> categoryService.createCategory(request, 1L));

        assertEquals("Category already exists", exception.getMessage());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void createCategory_missingParentCategoryThrowsException() {
        CategoryRequest request = request("Child", 99L);

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> categoryService.createCategory(request, 1L));

        assertEquals("Parent category not found", exception.getMessage());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void createCategory_parentBelongingToAnotherUserThrowsException() {
        CategoryRequest request = request("Child", 30L);

        User anotherUser = new User();
        anotherUser.setId(2L);
        anotherUser.setEmail("other@example.com");

        Category parent = category(30L, "Other Parent");
        parent.setUser(anotherUser);

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.findById(30L)).thenReturn(Optional.of(parent));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> categoryService.createCategory(request, 1L));

        assertEquals("You cannot use another user's category", exception.getMessage());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void createCategory_enforcesCategoryOwnershipAndDuplicateScope() {
        CategoryRequest request = request("  Shared  ", null);

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.existsByNameAndUserId("Shared", 1L))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(31L);
            return saved;
        });

        CategoryResponse result = categoryService.createCategory(request, 1L);

        assertEquals(31L, result.getId());

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertEquals(user, captor.getValue().getUser());
        verify(categoryRepository).existsByNameAndUserId("Shared", 1L);
        verify(categoryRepository, never())
                .existsByNameAndUserIdAndParentCategory_Id(any(), any(), any());
    }

    @Test
    void createCategory_successfullyCreatesChildCategory() {
        CategoryRequest request = request("  Projects  ", 40L);

        Category parent = category(40L, "Work");
        parent.setUser(user);

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.findById(40L)).thenReturn(Optional.of(parent));
        when(categoryRepository
                .existsByNameAndUserIdAndParentCategory_Id(
                        "Projects", 1L, 40L))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(41L);
            saved.setCreatedAt(LocalDateTime.of(2026, 2, 1, 12, 0));
            return saved;
        });

        CategoryResponse result = categoryService.createCategory(request, 1L);

        assertEquals(41L, result.getId());
        assertEquals("Projects", result.getName());
        assertEquals(40L, result.getParentCategoryId());

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());

        assertEquals("Projects", captor.getValue().getName());
        assertEquals(parent, captor.getValue().getParentCategory());
        assertEquals(user, captor.getValue().getUser());

        verify(categoryRepository)
                .existsByNameAndUserIdAndParentCategory_Id(
                        "Projects", 1L, 40L);
    }

    @Test
    void auditLogging_verifiesExactCategoryOperationArguments() {
        Category category = category(50L, "Audit");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findByUserId(1L)).thenReturn(List.of(category));

        categoryService.getCategories(1L);

        verify(auditLogService).logEvent(
                user,
                "CATEGORIES_LISTED",
                "User accessed category list",
                "CATEGORY_COLLECTION",
                null,
                TEST_IP
        );

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.existsByNameAndUserId("Audit", 1L))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(51L);
            return saved;
        });

        categoryService.createCategory(request("Audit", null), 1L);

        verify(auditLogService).logEvent(
                user,
                "CATEGORY_CREATED",
                "Category created successfully",
                "CATEGORY",
                51L,
                TEST_IP
        );
    }

    @Test
    void invalidCategoryInput_appliesSanitizationWithoutBeanValidation() {
        CategoryRequest nullNameRequest = request(null, null);

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.existsByNameAndUserId(null, 1L))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(60L);
            return saved;
        });

        CategoryResponse nullNameResult =
                categoryService.createCategory(nullNameRequest, 1L);

        assertEquals(60L, nullNameResult.getId());

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertNull(captor.getValue().getName());

        CategoryRequest blankNameRequest = request("   ", null);

        when(categoryRepository.existsByNameAndUserId("", 1L))
                .thenReturn(true);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> categoryService.createCategory(blankNameRequest, 1L));

        assertEquals("Category already exists", exception.getMessage());
    }

    @Test
    void repositorySaveAndRetrieval_verifySaveAndFindByUserId() {
        Category savedCategory = category(70L, "Finance");

        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(categoryRepository.existsByNameAndUserId("Finance", 1L))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class)))
                .thenReturn(savedCategory);

        CategoryResponse created =
                categoryService.createCategory(request("Finance", null), 1L);

        assertEquals(70L, created.getId());
        assertEquals("Finance", created.getName());

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertEquals("Finance", captor.getValue().getName());

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findByUserId(1L))
                .thenReturn(List.of(savedCategory));

        List<CategoryResponse> retrieved = categoryService.getCategories(1L);

        assertEquals(1, retrieved.size());
        assertEquals(70L, retrieved.getFirst().getId());
        assertEquals("Finance", retrieved.getFirst().getName());
        verify(categoryRepository).findByUserId(1L);
    }

    private CategoryRequest request(String name, Long parentCategoryId) {
        CategoryRequest request = new CategoryRequest();
        request.setName(name);
        request.setParentCategoryId(parentCategoryId);
        return request;
    }

    private Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        category.setUser(user);
        category.setParentCategory(null);
        category.setCreatedAt(LocalDateTime.of(2026, 3, 1, 12, 0));
        return category;
    }
}
