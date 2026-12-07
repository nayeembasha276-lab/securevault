package com.securevault.controller;

import com.securevault.config.SecurityConfig;
import com.securevault.dto.CategoryRequest;
import com.securevault.dto.CategoryResponse;
import com.securevault.entity.User;
import com.securevault.exception.GlobalExceptionHandler;
import com.securevault.repository.UserRepository;
import com.securevault.service.CategoryService;
import com.securevault.service.CustomUserDetailsService;
import com.securevault.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void createCategory_successReturns201() throws Exception {
        User user = user(1L, "user@example.com");
        CategoryResponse category = categoryResponse(10L, "Personal", null);
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(categoryService.createCategory(any(CategoryRequest.class), eq(1L))).thenReturn(category);

        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content("{\"name\":\"Personal\",\"parentCategoryId\":null}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.name").value("Personal"))
                .andExpect(jsonPath("$.parentCategoryId").doesNotExist());

        verify(categoryService).createCategory(any(CategoryRequest.class), eq(1L));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void createCategory_blankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content("{\"name\":\"   \",\"parentCategoryId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void createCategory_nameTooLongReturns400() throws Exception {
        String name = "x".repeat(101);

        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content("{\"name\":\"" + name + "\",\"parentCategoryId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getCategories_successReturns200() throws Exception {
        User user = user(1L, "user@example.com");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(categoryService.getCategories(eq(1L))).thenReturn(List.of(
                categoryResponse(20L, "Personal", null),
                categoryResponse(21L, "Work", null)
        ));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20L))
                .andExpect(jsonPath("$[0].name").value("Personal"))
                .andExpect(jsonPath("$[1].id").value(21L));

        verify(categoryService).getCategories(eq(1L));
    }

    @Test
    void categoryEndpoints_missingAuthenticationReturns401() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content("{\"name\":\"Personal\"}"))
                .andExpect(status().isUnauthorized());
    }

    private User user(Long id, String email) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        return user;
    }

    private CategoryResponse categoryResponse(Long id, String name, Long parentId) {
        CategoryResponse response = new CategoryResponse();
        response.setId(id);
        response.setName(name);
        response.setParentCategoryId(parentId);
        response.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        return response;
    }
}
