package com.medical.health.repository;

import com.medical.health.entity.PurchaseOrder;
import com.medical.health.entity.PurchaseOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    boolean existsByOrderNumberIgnoreCase(String orderNumber);

    @Query("""
            SELECT po FROM PurchaseOrder po
            WHERE po.hospital.id = :hospitalId
              AND (:status IS NULL OR po.status = :status)
              AND (:supplierId IS NULL OR po.supplier.id = :supplierId)
              AND (:search IS NULL OR LOWER(po.orderNumber) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<PurchaseOrder> search(@Param("hospitalId") UUID hospitalId,
                               @Param("search") String search,
                               @Param("status") PurchaseOrderStatus status,
                               @Param("supplierId") UUID supplierId,
                               Pageable pageable);
}
