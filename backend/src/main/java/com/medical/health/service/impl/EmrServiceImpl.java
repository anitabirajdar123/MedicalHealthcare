package com.medical.health.service.impl;

import com.medical.health.dto.EmrVisitRequest;
import com.medical.health.dto.EmrVisitResponse;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.EmrVisit;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.repository.AppointmentRepository;
import com.medical.health.repository.EmrVisitRepository;
import com.medical.health.service.EmrService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmrServiceImpl implements EmrService {

    private final EmrVisitRepository emrVisitRepository;
    private final AppointmentRepository appointmentRepository;

    public EmrServiceImpl(EmrVisitRepository emrVisitRepository, AppointmentRepository appointmentRepository) {
        this.emrVisitRepository = emrVisitRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Override
    @Transactional
    public EmrVisitResponse createVisit(EmrVisitRequest request) {
        Appointment appointment = appointmentRepository.findById(request.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        EmrVisit visit = new EmrVisit();
        visit.setAppointment(appointment);
        visit.setSymptoms(request.symptoms());
        visit.setDiagnosis(request.diagnosis());
        visit.setVitals(request.vitals());
        visit.setNotes(request.notes());

        EmrVisit saved = emrVisitRepository.save(visit);
        return new EmrVisitResponse(
                saved.getId(),
                saved.getAppointment().getId(),
                saved.getSymptoms(),
                saved.getDiagnosis(),
                saved.getVitals(),
                saved.getNotes(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }
}
