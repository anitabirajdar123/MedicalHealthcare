package com.medical.health;

import com.medical.health.dto.BillingRequest;
import com.medical.health.dto.BillingResponse;
import com.medical.health.entity.Billing;
import com.medical.health.repository.BillingRepository;
import com.medical.health.service.impl.BillingServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillingServiceImplTest {

    @Mock
    private BillingRepository billingRepository;

    @InjectMocks
    private BillingServiceImpl billingService;

    @Test
    void createBillingShouldReturnResponse() {
        BillingRequest request = new BillingRequest(UUID.randomUUID(), "INS-001", new BigDecimal("100.00"), "PAID");
        when(billingRepository.save(any(Billing.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BillingResponse response = billingService.createBilling(request);

        assertNotNull(response);
        assertEquals("INS-001", response.insurancePolicyNumber());
    }
}
