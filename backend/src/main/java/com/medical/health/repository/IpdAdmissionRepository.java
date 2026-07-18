package com.medical.health.repository;

import com.medical.health.entity.IpdAdmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface IpdAdmissionRepository extends JpaRepository<IpdAdmission, UUID> {
}
