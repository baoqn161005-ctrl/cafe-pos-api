package com.cafepos.demo.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SetUserActiveRequest(
    @NotNull(message = "Thiếu trạng thái active") Boolean active,
    @Size(max = 255) String reason
) {}
