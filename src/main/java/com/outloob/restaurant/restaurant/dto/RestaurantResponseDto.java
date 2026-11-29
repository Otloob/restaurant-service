package com.outloob.restaurant.restaurant.dto;

import com.outloob.restaurant.restaurant.entity.Address;
import java.util.List;
import java.util.UUID;

public record RestaurantResponseDto(
        UUID id,
        String name,
        String description,
        double latitude,
        double longitude,
        int deliveryRadiusM,
        double rating,
        int ratingCount,
        Address address,
        List<OpeningHoursDto> openingHours
) {
}
