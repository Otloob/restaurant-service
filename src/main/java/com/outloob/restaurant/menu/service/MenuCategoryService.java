package com.outloob.restaurant.menu.service;

import com.outloob.restaurant.common.ApiResponse;
import com.outloob.restaurant.common.exception.InvalidRequestException;
import com.outloob.restaurant.common.exception.ResourceNotFoundException;
import com.outloob.restaurant.menu.dto.MenuCategoryRequestDto;
import com.outloob.restaurant.menu.dto.MenuCategoryResponseDto;
import com.outloob.restaurant.menu.entity.MenuCategory;
import com.outloob.restaurant.menu.mapper.MenuMapper;
import com.outloob.restaurant.menu.repository.MenuCategoryRepository;
import com.outloob.restaurant.menu.repository.MenuItemRepository;
import com.outloob.restaurant.restaurant.entity.Restaurant;
import com.outloob.restaurant.restaurant.service.RestaurantAccessService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@AllArgsConstructor
public class MenuCategoryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final MenuCategoryRepository menuCategoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final RestaurantAccessService restaurantAccessService;

    @Transactional
    public MenuCategoryResponseDto createCategory(UUID restaurantId, MenuCategoryRequestDto request,
                                                  UUID ownerId) {
        Restaurant restaurant = requireMerchant(restaurantId, ownerId);
        MenuCategory category = MenuMapper.toEntity(request, restaurant);
        return MenuMapper.toResponseDto(menuCategoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public ApiResponse.PagedData<MenuCategoryResponseDto> getCategories(
            UUID restaurantId, int page, int limit, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        validatePagination(page, limit);
        return ApiResponse.PagedData.from(menuCategoryRepository
                .findAllByRestaurant_Id(restaurantId, PageRequest.of(page, limit, Sort.by("id")))
                .map(MenuMapper::toResponseDto));
    }

    @Transactional(readOnly = true)
    public MenuCategoryResponseDto getCategory(UUID restaurantId, UUID categoryId, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        return MenuMapper.toResponseDto(findCategory(restaurantId, categoryId));
    }

    @Transactional
    public MenuCategoryResponseDto updateCategory(
            UUID restaurantId, UUID categoryId, MenuCategoryRequestDto request, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        MenuCategory category = findCategory(restaurantId, categoryId);
        category.setName(request.name());
        category.setDescription(request.description());
        return MenuMapper.toResponseDto(menuCategoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(UUID restaurantId, UUID categoryId, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        MenuCategory category = findCategory(restaurantId, categoryId);
        if (menuItemRepository.existsByCategory_Id(categoryId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete a menu category that still contains menu items.");
        }
        menuCategoryRepository.delete(category);
    }

    private Restaurant requireMerchant(UUID restaurantId, UUID ownerId) {
        if (ownerId == null) {
            throw new InvalidRequestException("X-User-Id is required.");
        }
        return restaurantAccessService.getForMerchant(restaurantId, ownerId);
    }

    private void validatePagination(int page, int limit) {
        if (page < 0) {
            throw new InvalidRequestException("page must be greater than or equal to 0.");
        }
        if (limit < 1 || limit > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("limit must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
    }

    private MenuCategory findCategory(UUID restaurantId, UUID categoryId) {
        return menuCategoryRepository.findByIdAndRestaurant_Id(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu category not found: " + categoryId));
    }
}
