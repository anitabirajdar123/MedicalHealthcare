package com.medical.health.repository;

import com.medical.health.entity.EmrVisit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EmrVisitRepository extends JpaRepository<EmrVisit, UUID> {
}
