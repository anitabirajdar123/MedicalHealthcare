package com.medical.health.controller;

import com.medical.health.dto.BillingRequest;
import com.medical.health.dto.BillingResponse;
import com.medical.health.service.BillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BillingResponse createBilling(@Valid @RequestBody BillingRequest request) {
        return billingService.createBilling(request);
    }

    @GetMapping
    public List<BillingResponse> getAllBillings() {
        return billingService.getAllBillings();
    }

    @GetMapping("/{id}")
    public BillingResponse getBilling(@PathVariable UUID id) {
        return billingService.getBilling(id);
    }

    @PutMapping("/{id}")
    public BillingResponse updateBilling(@PathVariable UUID id, @Valid @RequestBody BillingRequest request) {
        return billingService.updateBilling(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBilling(@PathVariable UUID id) {
        billingService.deleteBilling(id);
    }
}
