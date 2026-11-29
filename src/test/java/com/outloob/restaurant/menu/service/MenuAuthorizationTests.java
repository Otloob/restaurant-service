package com.outloob.restaurant.menu.service;

import com.outloob.restaurant.common.exception.InvalidRequestException;
import com.outloob.restaurant.common.exception.ResourceNotFoundException;
import com.outloob.restaurant.menu.dto.MenuCategoryRequestDto;
import com.outloob.restaurant.menu.dto.MenuItemRequestDto;
import com.outloob.restaurant.menu.entity.MenuCategory;
import com.outloob.restaurant.menu.entity.MenuItem;
import com.outloob.restaurant.menu.repository.MenuCategoryRepository;
import com.outloob.restaurant.menu.repository.MenuItemRepository;
import com.outloob.restaurant.restaurant.entity.Restaurant;
import com.outloob.restaurant.restaurant.service.RestaurantAccessService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MenuAuthorizationTests {

    private final MenuCategoryRepository categoryRepository = mock(MenuCategoryRepository.class);
    private final MenuItemRepository itemRepository = mock(MenuItemRepository.class);
    private final RestaurantAccessService accessService = mock(RestaurantAccessService.class);

    private final MenuCategoryService categoryService =
            new MenuCategoryService(categoryRepository, itemRepository, accessService);
    private final MenuItemService itemService =
            new MenuItemService(itemRepository, categoryRepository, accessService);

    @Test
    void categoryOperationsRejectMissingOwner() {
        UUID restaurantId = UUID.randomUUID();
        MenuCategoryRequestDto request = new MenuCategoryRequestDto("Drinks", null);

        assertThatThrownBy(() -> categoryService.createCategory(restaurantId, request, null))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> categoryService.getCategory(restaurantId, UUID.randomUUID(), null))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> categoryService.deleteCategory(restaurantId, UUID.randomUUID(), null))
                .isInstanceOf(InvalidRequestException.class);

        verifyNoInteractions(categoryRepository, accessService);
    }

    @Test
    void itemOperationsRejectMissingOwner() {
        UUID restaurantId = UUID.randomUUID();
        MenuItemRequestDto request = new MenuItemRequestDto(
                UUID.randomUUID(), "Latte", null, 4.5, null, true, null);

        assertThatThrownBy(() -> itemService.createItem(restaurantId, request, null))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> itemService.getItem(restaurantId, UUID.randomUUID(), null))
                .isInstanceOf(InvalidRequestException.class);

        verifyNoInteractions(itemRepository, accessService);
    }

    @Test
    void categoryCreationChecksRestaurantOwnership() {
        UUID restaurantId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Restaurant restaurant = Restaurant.builder().id(restaurantId).ownerId(ownerId).build();
        when(accessService.getForMerchant(restaurantId, ownerId)).thenReturn(restaurant);
        when(categoryRepository.save(any(MenuCategory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        categoryService.createCategory(restaurantId, new MenuCategoryRequestDto("Drinks", null), ownerId);

        verify(accessService).getForMerchant(restaurantId, ownerId);
        verify(categoryRepository).save(any(MenuCategory.class));
    }

    @Test
    void deletingNonEmptyCategoryReturnsConflict() {
        UUID restaurantId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Restaurant restaurant = Restaurant.builder().id(restaurantId).ownerId(ownerId).build();
        MenuCategory category = MenuCategory.builder().id(categoryId).restaurant(restaurant).build();
        when(accessService.getForMerchant(restaurantId, ownerId)).thenReturn(restaurant);
        when(categoryRepository.findByIdAndRestaurant_Id(categoryId, restaurantId))
                .thenReturn(Optional.of(category));
        when(itemRepository.existsByCategory_Id(categoryId)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.deleteCategory(restaurantId, categoryId, ownerId))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        verify(categoryRepository, never()).delete(any(MenuCategory.class));
    }

    @Test
    void itemCreationRejectsCategoryFromAnotherRestaurant() {
        UUID restaurantId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Restaurant restaurant = Restaurant.builder().id(restaurantId).ownerId(ownerId).build();
        when(accessService.getForMerchant(restaurantId, ownerId)).thenReturn(restaurant);
        when(categoryRepository.findByIdAndRestaurant_Id(categoryId, restaurantId))
                .thenReturn(Optional.empty());

        MenuItemRequestDto request = new MenuItemRequestDto(
                categoryId, "Latte", null, 4.5, null, true, null);

        assertThatThrownBy(() -> itemService.createItem(restaurantId, request, ownerId))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(itemRepository, never()).save(any(MenuItem.class));
    }

    @Test
    void itemListingRejectsInvalidPagination() {
        UUID restaurantId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        when(accessService.getForMerchant(restaurantId, ownerId))
                .thenReturn(Restaurant.builder().id(restaurantId).ownerId(ownerId).build());

        assertThatThrownBy(() -> itemService.getItems(restaurantId, null, -1, 20, ownerId))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> itemService.getItems(restaurantId, null, 0, 101, ownerId))
                .isInstanceOf(InvalidRequestException.class);
    }
}
