package com.outloob.restaurant.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MenuCategoryRequestDto(

        @NotBlank
        @Size(max = 255)
        String name,

        @Size(max = 255)
        String description
) {
}
