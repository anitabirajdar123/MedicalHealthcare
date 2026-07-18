package com.medical.health.repository;

import com.medical.health.entity.LabOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LabOrderRepository extends JpaRepository<LabOrder, UUID> {
}
