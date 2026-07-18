package com.medical.health.service.impl;

import com.medical.health.dto.BillingRequest;
import com.medical.health.dto.BillingResponse;
import com.medical.health.entity.Billing;
import com.medical.health.repository.BillingRepository;
import com.medical.health.service.BillingService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class BillingServiceImpl implements BillingService {

    private final BillingRepository billingRepository;

    public BillingServiceImpl(BillingRepository billingRepository) {
        this.billingRepository = billingRepository;
    }

    @Override
    public BillingResponse createBilling(BillingRequest request) {
        Billing billing = new Billing();
        billing.setPatientId(request.patientId());
        billing.setInsurancePolicyNumber(request.insurancePolicyNumber());
        billing.setAmount(request.amount());
        billing.setStatus(request.status());
        return toResponse(billingRepository.save(billing));
    }

    @Override
    public List<BillingResponse> getAllBillings() {
        return billingRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public BillingResponse getBilling(UUID id) {
        return toResponse(billingRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Billing not found")));
    }

    @Override
    public BillingResponse updateBilling(UUID id, BillingRequest request) {
        Billing billing = billingRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Billing not found"));
        billing.setPatientId(request.patientId());
        billing.setInsurancePolicyNumber(request.insurancePolicyNumber());
        billing.setAmount(request.amount());
        billing.setStatus(request.status());
        return toResponse(billingRepository.save(billing));
    }

    @Override
    public void deleteBilling(UUID id) {
        billingRepository.deleteById(id);
    }

    private BillingResponse toResponse(Billing billing) {
        return new BillingResponse(billing.getId(), billing.getPatientId(), billing.getInsurancePolicyNumber(), billing.getAmount(), billing.getStatus());
    }
}
