package com.cafepos.demo.category.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
    @NotBlank(message = "Tên nhóm món không được để trống")
    @Size(max = 80)
    String name,

    @Min(value = 0, message = "Thứ tự hiển thị phải từ 0 trở lên")
    Integer displayOrder
) {}
