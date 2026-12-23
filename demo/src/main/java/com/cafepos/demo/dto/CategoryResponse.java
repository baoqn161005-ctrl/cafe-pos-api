package com.cafepos.demo.dto;

import java.time.Instant;

import com.cafepos.demo.entity.Category;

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
