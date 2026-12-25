package com.cafepos.demo.category.dto;

import com.cafepos.demo.category.entity.Category;
import java.time.Instant;

public record CategoryResponse(
    Long id,
    String name,
    int displayOrder,
    boolean active,
    Instant createdAt
) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDisplayOrder(), c.isActive(), c.getCreatedAt());
    }
}
