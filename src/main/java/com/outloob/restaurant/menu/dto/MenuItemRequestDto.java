package com.outloob.restaurant.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record MenuItemRequestDto(
        @NotNull
        UUID categoryId,

        @NotBlank
        @Size(max = 255)
        String name,

        @Size(max = 255)
        String description,

        @NotNull
        @Positive
        Double price,

        @Size(max = 255)
        String imageUrl,

        Boolean available,

        @Size(max = 255)
        String tag
) {
    public MenuItemRequestDto {
        if (available == null) {
            available = true;
        }
    }
}
