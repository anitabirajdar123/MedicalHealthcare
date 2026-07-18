package com.medical.health.repository;

import com.medical.health.entity.OpdEncounter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OpdEncounterRepository extends JpaRepository<OpdEncounter, UUID> {
}
