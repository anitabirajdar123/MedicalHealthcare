package com.medical.health.repository;

import com.medical.health.dto.StockBalanceView;
import com.medical.health.entity.StockLedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Access to the append-only stock ledger. All on-hand quantities are aggregated here rather than
 * stored, so a balance can never drift from the movement history that produced it.
 */
@Repository
public interface StockLedgerEntryRepository extends JpaRepository<StockLedgerEntry, UUID> {

    /**
     * @return current on-hand quantity for an item in a warehouse, {@code 0} when no movements exist
     */
    @Query("""
            SELECT COALESCE(SUM(e.quantityDelta), 0) FROM StockLedgerEntry e
            WHERE e.item.id = :itemId AND e.warehouse.id = :warehouseId
            """)
    long findBalance(@Param("itemId") UUID itemId, @Param("warehouseId") UUID warehouseId);

    /**
     * Balances for every item/warehouse pair that has movements, optionally narrowed to one
     * warehouse. Items never stocked anywhere are omitted.
     */
    @Query("""
            SELECT new com.medical.health.dto.StockBalanceView(
                       i.id, i.itemCode, i.name, w.id, w.name,
                       COALESCE(SUM(e.quantityDelta), 0), i.reorderLevel)
            FROM StockLedgerEntry e
            JOIN e.item i
            JOIN e.warehouse w
            WHERE i.hospital.id = :hospitalId
              AND (:warehouseId IS NULL OR w.id = :warehouseId)
            GROUP BY i.id, i.itemCode, i.name, w.id, w.name, i.reorderLevel
            ORDER BY i.name ASC
            """)
    List<StockBalanceView> findBalances(@Param("hospitalId") UUID hospitalId,
                                        @Param("warehouseId") UUID warehouseId);

    /**
     * Item/warehouse pairs whose balance has fallen to or below the item's reorder level.
     */
    @Query("""
            SELECT new com.medical.health.dto.StockBalanceView(
                       i.id, i.itemCode, i.name, w.id, w.name,
                       COALESCE(SUM(e.quantityDelta), 0), i.reorderLevel)
            FROM StockLedgerEntry e
            JOIN e.item i
            JOIN e.warehouse w
            WHERE i.hospital.id = :hospitalId
              AND i.active = TRUE
            GROUP BY i.id, i.itemCode, i.name, w.id, w.name, i.reorderLevel
            HAVING COALESCE(SUM(e.quantityDelta), 0) <= i.reorderLevel
            ORDER BY i.name ASC
            """)
    List<StockBalanceView> findLowStock(@Param("hospitalId") UUID hospitalId);

    @Query("""
            SELECT e FROM StockLedgerEntry e
            WHERE e.item.id = :itemId
              AND (:warehouseId IS NULL OR e.warehouse.id = :warehouseId)
            """)
    Page<StockLedgerEntry> findMovements(@Param("itemId") UUID itemId,
                                         @Param("warehouseId") UUID warehouseId,
                                         Pageable pageable);
}
