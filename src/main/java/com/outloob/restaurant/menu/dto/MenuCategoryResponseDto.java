package com.outloob.restaurant.menu.dto;

import java.util.UUID;

public record MenuCategoryResponseDto(
        UUID id,
        String name,
        String description
) {
}
