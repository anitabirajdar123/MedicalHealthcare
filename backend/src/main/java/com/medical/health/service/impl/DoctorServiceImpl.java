package com.medical.health.service.impl;

import com.medical.health.dto.DoctorRequest;
import com.medical.health.dto.DoctorResponse;
import com.medical.health.entity.Department;
import com.medical.health.entity.Doctor;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.repository.DepartmentRepository;
import com.medical.health.repository.DoctorRepository;
import com.medical.health.service.DoctorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;

    public DoctorServiceImpl(DoctorRepository doctorRepository, DepartmentRepository departmentRepository) {
        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
    }

    @Override
    @Transactional
    public DoctorResponse createDoctor(DoctorRequest request) {
        if (doctorRepository.findByDoctorNumber(request.doctorNumber()).isPresent()) {
            throw new BadRequestException("Doctor number already exists");
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        Doctor doctor = new Doctor();
        doctor.setDoctorNumber(request.doctorNumber());
        doctor.setFirstName(request.firstName());
        doctor.setLastName(request.lastName());
        doctor.setQualification(request.qualification());
        doctor.setSpecialization(request.specialization());
        doctor.setExperienceYears(request.experienceYears());
        doctor.setConsultationFee(request.consultationFee());
        doctor.setActive(request.active());
        doctor.setDepartment(department);

        Doctor saved = doctorRepository.save(doctor);
        return new DoctorResponse(
                saved.getId(),
                saved.getDoctorNumber(),
                saved.getFirstName(),
                saved.getLastName(),
                saved.getQualification(),
                saved.getSpecialization(),
                saved.getExperienceYears(),
                saved.getConsultationFee(),
                saved.isActive(),
                saved.getDepartment().getId(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }
}
