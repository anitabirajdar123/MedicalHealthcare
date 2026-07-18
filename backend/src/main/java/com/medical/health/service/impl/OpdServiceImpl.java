package com.medical.health.service.impl;

import com.medical.health.dto.OpdEncounterRequest;
import com.medical.health.dto.OpdEncounterResponse;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.OpdEncounter;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.repository.AppointmentRepository;
import com.medical.health.repository.OpdEncounterRepository;
import com.medical.health.service.OpdService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OpdServiceImpl implements OpdService {

    private final OpdEncounterRepository opdEncounterRepository;
    private final AppointmentRepository appointmentRepository;

    public OpdServiceImpl(OpdEncounterRepository opdEncounterRepository, AppointmentRepository appointmentRepository) {
        this.opdEncounterRepository = opdEncounterRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Override
    @Transactional
    public OpdEncounterResponse createEncounter(OpdEncounterRequest request) {
        Appointment appointment = appointmentRepository.findById(request.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        OpdEncounter encounter = new OpdEncounter();
        encounter.setAppointment(appointment);
        encounter.setNotes(request.notes());
        encounter.setPrescription(request.prescription());
        encounter.setBillingAmount(request.billingAmount());

        OpdEncounter saved = opdEncounterRepository.save(encounter);
        return new OpdEncounterResponse(
                saved.getId(),
                saved.getAppointment().getId(),
                saved.getNotes(),
                saved.getPrescription(),
                saved.getBillingAmount(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }
}
