package com.securevault.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CategoryResponse {

    private Long id;

    private String name;

    private Long parentCategoryId;

    private LocalDateTime createdAt;
}