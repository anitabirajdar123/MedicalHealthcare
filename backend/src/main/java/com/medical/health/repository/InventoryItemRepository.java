package com.medical.health.repository;

import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.ItemCategory;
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
public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    boolean existsByHospitalIdAndItemCodeIgnoreCase(UUID hospitalId, String itemCode);

    /**
     * Loads an item under a pessimistic write lock.
     *
     * <p>Stock movements read the current balance and then append a row. Without serialising on the
     * item, two concurrent issues can both observe sufficient stock and drive the balance negative.
     * Locking the item row makes the check-then-append sequence atomic per item.</p>
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItem i WHERE i.id = :id")
    Optional<InventoryItem> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT i FROM InventoryItem i
            WHERE i.hospital.id = :hospitalId
              AND (:category IS NULL OR i.category = :category)
              AND (:active IS NULL OR i.active = :active)
              AND (:search IS NULL
                   OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(i.itemCode) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<InventoryItem> search(@Param("hospitalId") UUID hospitalId,
                               @Param("search") String search,
                               @Param("category") ItemCategory category,
                               @Param("active") Boolean active,
                               Pageable pageable);
}
