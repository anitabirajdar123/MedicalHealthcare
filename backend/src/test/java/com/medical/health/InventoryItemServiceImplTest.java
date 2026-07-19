package com.medical.health;

import com.medical.health.dto.InventoryItemRequest;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.ItemCategory;
import com.medical.health.entity.Supplier;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.InventoryItemMapper;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.InventoryItemRepository;
import com.medical.health.repository.SupplierRepository;
import com.medical.health.service.impl.InventoryItemServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryItemServiceImplTest {

    @Mock
    private InventoryItemRepository itemRepository;
    @Mock
    private HospitalRepository hospitalRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private InventoryItemMapper itemMapper;

    private InventoryItemServiceImpl itemService;

    private Hospital hospital;

    @BeforeEach
    void setUp() {
        itemService = new InventoryItemServiceImpl(itemRepository, hospitalRepository, supplierRepository, itemMapper);

        hospital = new Hospital();
        hospital.setId(UUID.randomUUID());

        when(hospitalRepository.findById(hospital.getId())).thenReturn(Optional.of(hospital));
        when(itemRepository.save(any(InventoryItem.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void createShouldPersistItem() {
        itemService.create(request(null));

        ArgumentCaptor<InventoryItem> captor = ArgumentCaptor.forClass(InventoryItem.class);
        verify(itemRepository).save(captor.capture());
        assertEquals("GLV-001", captor.getValue().getItemCode());
        assertEquals(ItemCategory.CONSUMABLE, captor.getValue().getCategory());
    }

    @Test
    void duplicateItemCodeShouldBeRejected() {
        when(itemRepository.existsByHospitalIdAndItemCodeIgnoreCase(any(), anyString())).thenReturn(true);

        assertThrows(BadRequestException.class, () -> itemService.create(request(null)));
        verify(itemRepository, never()).save(any(InventoryItem.class));
    }

    @Test
    void unknownHospitalShouldBeRejected() {
        InventoryItemRequest request = new InventoryItemRequest(UUID.randomUUID(), null, "GLV-001", "Gloves",
                null, ItemCategory.CONSUMABLE, "BOX", 10, BigDecimal.ONE, false);

        assertThrows(ResourceNotFoundException.class, () -> itemService.create(request));
    }

    @Test
    void supplierFromAnotherHospitalShouldBeRejected() {
        Hospital otherHospital = new Hospital();
        otherHospital.setId(UUID.randomUUID());
        Supplier supplier = new Supplier();
        supplier.setId(UUID.randomUUID());
        supplier.setHospital(otherHospital);
        when(supplierRepository.findById(supplier.getId())).thenReturn(Optional.of(supplier));

        assertThrows(BadRequestException.class, () -> itemService.create(request(supplier.getId())));
    }

    @Test
    void deactivateShouldSoftDelete() {
        InventoryItem item = new InventoryItem();
        item.setId(UUID.randomUUID());
        item.setActive(true);
        when(itemRepository.findById(item.getId())).thenReturn(Optional.of(item));

        itemService.deactivate(item.getId());

        assertFalse(item.isActive());
        verify(itemRepository).save(item);
    }

    private InventoryItemRequest request(UUID supplierId) {
        return new InventoryItemRequest(hospital.getId(), supplierId, "GLV-001", "Surgical Gloves",
                "Latex free", ItemCategory.CONSUMABLE, "BOX", 20, new BigDecimal("2.50"), false);
    }
}
