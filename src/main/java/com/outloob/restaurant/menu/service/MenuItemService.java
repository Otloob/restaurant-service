package com.outloob.restaurant.menu.service;

import com.outloob.restaurant.common.ApiResponse;
import com.outloob.restaurant.common.exception.InvalidRequestException;
import com.outloob.restaurant.common.exception.ResourceNotFoundException;
import com.outloob.restaurant.menu.dto.MenuItemRequestDto;
import com.outloob.restaurant.menu.dto.MenuItemResponseDto;
import com.outloob.restaurant.menu.entity.MenuCategory;
import com.outloob.restaurant.menu.entity.MenuItem;
import com.outloob.restaurant.menu.mapper.MenuItemMapper;
import com.outloob.restaurant.menu.repository.MenuCategoryRepository;
import com.outloob.restaurant.menu.repository.MenuItemRepository;
import com.outloob.restaurant.restaurant.service.RestaurantAccessService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@AllArgsConstructor
public class MenuItemService {

    private static final int MAX_PAGE_SIZE = 100;

    private final MenuItemRepository menuItemRepository;
    private final MenuCategoryRepository menuCategoryRepository;
    private final RestaurantAccessService restaurantAccessService;

    @Transactional
    public MenuItemResponseDto createItem(UUID restaurantId, MenuItemRequestDto request, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        MenuCategory category = findCategory(restaurantId, request.categoryId());
        MenuItem item = MenuItemMapper.toEntity(request, category);
        return MenuItemMapper.toResponseDto(menuItemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public ApiResponse.PagedData<MenuItemResponseDto> getItems(
            UUID restaurantId, UUID categoryId, int page, int limit, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        validatePagination(page, limit);
        if (categoryId != null) {
            findCategory(restaurantId, categoryId);
        }
        var pageable = PageRequest.of(page, limit, Sort.by("id"));
        var items = categoryId == null
                ? menuItemRepository.findAllByCategory_Restaurant_Id(restaurantId, pageable)
                : menuItemRepository.findAllByCategory_IdAndCategory_Restaurant_Id(
                        categoryId, restaurantId, pageable);
        return ApiResponse.PagedData.from(items.map(MenuItemMapper::toResponseDto));
    }

    @Transactional(readOnly = true)
    public MenuItemResponseDto getItem(UUID restaurantId, UUID itemId, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        return MenuItemMapper.toResponseDto(findItem(restaurantId, itemId));
    }

    @Transactional
    public MenuItemResponseDto updateItem(
            UUID restaurantId, UUID itemId, MenuItemRequestDto request, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        MenuItem item = findItem(restaurantId, itemId);
        MenuCategory category = findCategory(restaurantId, request.categoryId());
        MenuItemMapper.updateEntity(item, request, category);
        return MenuItemMapper.toResponseDto(menuItemRepository.save(item));
    }

    @Transactional
    public void deleteItem(UUID restaurantId, UUID itemId, UUID ownerId) {
        requireMerchant(restaurantId, ownerId);
        menuItemRepository.delete(findItem(restaurantId, itemId));
    }

    private void requireMerchant(UUID restaurantId, UUID ownerId) {
        if (ownerId == null) {
            throw new InvalidRequestException("X-User-Id is required.");
        }
        restaurantAccessService.getForMerchant(restaurantId, ownerId);
    }

    private void validatePagination(int page, int limit) {
        if (page < 0) {
            throw new InvalidRequestException("page must be greater than or equal to 0.");
        }
        if (limit < 1 || limit > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("limit must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
    }

    private MenuItem findItem(UUID restaurantId, UUID itemId) {
        return menuItemRepository.findByIdAndCategory_Restaurant_Id(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found: " + itemId));
    }

    private MenuCategory findCategory(UUID restaurantId, UUID categoryId) {
        if (categoryId == null) {
            throw new InvalidRequestException("Category ID is required.");
        }
        return menuCategoryRepository.findByIdAndRestaurant_Id(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu category not found: " + categoryId));
    }
}
