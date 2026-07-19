package com.medical.health.repository;

import com.medical.health.entity.Warehouse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface WarehouseRepository extends JpaRepository<Warehouse, UUID> {

    boolean existsByHospitalIdAndCodeIgnoreCase(UUID hospitalId, String code);

    @Query("""
            SELECT w FROM Warehouse w
            WHERE w.hospital.id = :hospitalId
              AND (:active IS NULL OR w.active = :active)
              AND (:search IS NULL
                   OR LOWER(w.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(w.code) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Warehouse> search(@Param("hospitalId") UUID hospitalId,
                           @Param("search") String search,
                           @Param("active") Boolean active,
                           Pageable pageable);
}
