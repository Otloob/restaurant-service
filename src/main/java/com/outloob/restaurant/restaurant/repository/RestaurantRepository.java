package com.outloob.restaurant.restaurant.repository;

import com.outloob.restaurant.restaurant.entity.Restaurant;
import com.outloob.restaurant.restaurant.enums.RestaurantStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RestaurantRepository extends JpaRepository<Restaurant, UUID> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsByPhoneNumberAndIdNot(String phoneNumber, UUID id);

    Optional<Restaurant> findByIdAndStatus(UUID id, RestaurantStatus status);

    Page<Restaurant> findAllByStatus(RestaurantStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Restaurant r where r.id = :id")
    Optional<Restaurant> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
        SELECT r FROM Restaurant r
        WHERE r.status = :status
        AND (:name IS NULL OR LOWER(r.name) LIKE LOWER(CONCAT('%', :name, '%')) ESCAPE '!')
        AND (:category IS NULL OR EXISTS (
            SELECT c.id FROM MenuCategory c
            WHERE c.restaurant.id = r.id AND LOWER(c.name) LIKE LOWER(CONCAT('%', :category, '%')) ESCAPE '!'
        ))
        AND (:dish IS NULL OR EXISTS (
            SELECT i.id FROM MenuCategory c JOIN MenuItem i ON i.category.id = c.id
            WHERE c.restaurant.id = r.id AND LOWER(i.name) LIKE LOWER(CONCAT('%', :dish, '%')) ESCAPE '!'
        ))
        AND (:tag IS NULL OR EXISTS (
            SELECT i.id FROM MenuCategory c JOIN MenuItem i ON i.category.id = c.id
            WHERE c.restaurant.id = r.id AND LOWER(i.tag) LIKE LOWER(CONCAT('%', :tag, '%')) ESCAPE '!'
        ))
        """)
    Page<Restaurant> searchRestaurants(
            @Param("status") RestaurantStatus status,
            @Param("name") String name,
            @Param("category") String category,
            @Param("dish") String dish,
            @Param("tag") String tag,
            Pageable pageable);
}
