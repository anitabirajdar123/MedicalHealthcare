package com.medical.health.repository;

import com.medical.health.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    boolean existsByHospitalIdAndCodeIgnoreCase(UUID hospitalId, String code);

    @Query("""
            SELECT s FROM Supplier s
            WHERE s.hospital.id = :hospitalId
              AND (:active IS NULL OR s.active = :active)
              AND (:search IS NULL
                   OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.code) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Supplier> search(@Param("hospitalId") UUID hospitalId,
                          @Param("search") String search,
                          @Param("active") Boolean active,
                          Pageable pageable);
}
