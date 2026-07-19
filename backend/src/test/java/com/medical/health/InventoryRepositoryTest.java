package com.medical.health;

import com.medical.health.dto.StockBalanceView;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.ItemCategory;
import com.medical.health.entity.StockLedgerEntry;
import com.medical.health.entity.StockMovementType;
import com.medical.health.entity.Warehouse;
import com.medical.health.repository.InventoryItemRepository;
import com.medical.health.repository.StockLedgerEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Executes the inventory queries against a real SQL engine.
 *
 * <p>The service tests mock the repositories, so nothing there would catch a malformed JPQL
 * constructor expression or an invalid aggregate. These tests run the statements for real.</p>
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class InventoryRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private StockLedgerEntryRepository ledgerRepository;
    @Autowired
    private InventoryItemRepository itemRepository;

    private Hospital hospital;
    private Warehouse central;
    private Warehouse ward;
    private InventoryItem gloves;

    @BeforeEach
    void setUp() {
        hospital = new Hospital();
        hospital.setName("General Hospital");
        hospital.setCode("GH-001");
        entityManager.persist(hospital);

        central = warehouse("CENTRAL", "Central Store");
        ward = warehouse("WARD-1", "Ward One Store");

        gloves = item("GLV-001", "Surgical Gloves", 20);
    }

    @Test
    void balanceShouldBeTheSumOfLedgerDeltas() {
        ledger(gloves, central, StockMovementType.RECEIPT, 100);
        ledger(gloves, central, StockMovementType.ISSUE, -30);
        entityManager.flush();

        assertEquals(70L, ledgerRepository.findBalance(gloves.getId(), central.getId()));
    }

    @Test
    void balanceShouldBeZeroWhenNoMovementsExist() {
        assertEquals(0L, ledgerRepository.findBalance(gloves.getId(), central.getId()));
    }

    @Test
    void balancesShouldBeGroupedPerWarehouse() {
        ledger(gloves, central, StockMovementType.RECEIPT, 100);
        ledger(gloves, ward, StockMovementType.RECEIPT, 15);
        entityManager.flush();

        List<StockBalanceView> balances = ledgerRepository.findBalances(hospital.getId(), null);

        assertEquals(2, balances.size());
        assertTrue(balances.stream().anyMatch(b -> b.warehouseName().equals("Central Store") && b.quantityOnHand() == 100));
        assertTrue(balances.stream().anyMatch(b -> b.warehouseName().equals("Ward One Store") && b.quantityOnHand() == 15));
    }

    @Test
    void balancesShouldBeNarrowedByWarehouseWhenSupplied() {
        ledger(gloves, central, StockMovementType.RECEIPT, 100);
        ledger(gloves, ward, StockMovementType.RECEIPT, 15);
        entityManager.flush();

        List<StockBalanceView> balances = ledgerRepository.findBalances(hospital.getId(), ward.getId());

        assertEquals(1, balances.size());
        assertEquals(15L, balances.get(0).quantityOnHand());
    }

    @Test
    void lowStockShouldReturnItemsAtOrBelowReorderLevel() {
        // Reorder level is 20; leaving 18 on hand must trip the alert.
        ledger(gloves, central, StockMovementType.RECEIPT, 50);
        ledger(gloves, central, StockMovementType.ISSUE, -32);

        InventoryItem masks = item("MSK-001", "Face Masks", 5);
        ledger(masks, central, StockMovementType.RECEIPT, 500);
        entityManager.flush();

        List<StockBalanceView> lowStock = ledgerRepository.findLowStock(hospital.getId());

        assertEquals(1, lowStock.size());
        assertEquals("Surgical Gloves", lowStock.get(0).itemName());
        assertEquals(18L, lowStock.get(0).quantityOnHand());
    }

    @Test
    void itemSearchShouldIgnoreNullFilters() {
        entityManager.flush();

        var page = itemRepository.search(hospital.getId(), null, null, null, PageRequest.of(0, 10));

        assertEquals(1, page.getTotalElements());
    }

    @Test
    void itemSearchShouldMatchOnNameAndCategory() {
        item("MSK-001", "Face Masks", 5);
        entityManager.flush();

        var byName = itemRepository.search(hospital.getId(), "glove", null, null, PageRequest.of(0, 10));
        var byCategory = itemRepository.search(hospital.getId(), null, ItemCategory.CONSUMABLE, true, PageRequest.of(0, 10));

        assertEquals(1, byName.getTotalElements());
        assertEquals("Surgical Gloves", byName.getContent().get(0).getName());
        assertEquals(2, byCategory.getTotalElements());
    }

    @Test
    void movementHistoryShouldBePageable() {
        ledger(gloves, central, StockMovementType.RECEIPT, 100);
        ledger(gloves, central, StockMovementType.ISSUE, -10);
        ledger(gloves, ward, StockMovementType.RECEIPT, 5);
        entityManager.flush();

        assertEquals(3, ledgerRepository.findMovements(gloves.getId(), null, PageRequest.of(0, 10)).getTotalElements());
        assertEquals(2, ledgerRepository.findMovements(gloves.getId(), central.getId(), PageRequest.of(0, 10)).getTotalElements());
    }

    private Warehouse warehouse(String code, String name) {
        Warehouse warehouse = new Warehouse();
        warehouse.setHospital(hospital);
        warehouse.setCode(code);
        warehouse.setName(name);
        entityManager.persist(warehouse);
        return warehouse;
    }

    private InventoryItem item(String code, String name, int reorderLevel) {
        InventoryItem item = new InventoryItem();
        item.setHospital(hospital);
        item.setItemCode(code);
        item.setName(name);
        item.setCategory(ItemCategory.CONSUMABLE);
        item.setUnitOfMeasure("BOX");
        item.setReorderLevel(reorderLevel);
        item.setUnitCost(new BigDecimal("2.50"));
        entityManager.persist(item);
        return item;
    }

    private void ledger(InventoryItem item, Warehouse warehouse, StockMovementType type, int delta) {
        StockLedgerEntry entry = new StockLedgerEntry();
        entry.setItem(item);
        entry.setWarehouse(warehouse);
        entry.setMovementType(type);
        entry.setQuantityDelta(delta);
        entry.setPerformedBy("tester");
        entityManager.persist(entry);
    }
}
