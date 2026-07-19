package com.medical.health.repository;

import com.medical.health.entity.StockTransfer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface StockTransferRepository extends JpaRepository<StockTransfer, UUID> {

    boolean existsByTransferNumberIgnoreCase(String transferNumber);

    @Query("""
            SELECT t FROM StockTransfer t
            WHERE t.item.hospital.id = :hospitalId
              AND (:itemId IS NULL OR t.item.id = :itemId)
            """)
    Page<StockTransfer> search(@Param("hospitalId") UUID hospitalId,
                               @Param("itemId") UUID itemId,
                               Pageable pageable);
}
