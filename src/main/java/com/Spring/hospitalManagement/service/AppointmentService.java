package com.Spring.hospitalManagement.service;

import com.Spring.hospitalManagement.dto.AppointmentResponseDto;
import com.Spring.hospitalManagement.dto.CreateAppointmentRequestDto;
import com.Spring.hospitalManagement.entity.Appointment;
import com.Spring.hospitalManagement.entity.Doctor;
import com.Spring.hospitalManagement.entity.Patient;
import com.Spring.hospitalManagement.entity.User;
import com.Spring.hospitalManagement.repository.AppointmentRepository;
import com.Spring.hospitalManagement.repository.DoctorRepository;
import com.Spring.hospitalManagement.repository.PatientRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.util.Assert;
import org.modelmapper.ModelMapper;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final ModelMapper modelMapper;

    @Transactional
    @PreAuthorize("hasRole('PATIENT') and #patientId == authentication.principal.id")
    public AppointmentResponseDto getAppointmentById(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentRepository.findByIdAndPatientId(appointmentId, patientId)
                .orElseThrow(() -> new EntityNotFoundException("Appointment not found"));
        return modelMapper.map(appointment, AppointmentResponseDto.class);
    }

    @Transactional
    @Secured("ROLE_PATIENT")
    public AppointmentResponseDto createNewAppointment(CreateAppointmentRequestDto createAppointmentRequestDto) {
        Long doctorId = createAppointmentRequestDto.getDoctorId();
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long patientId = user.getId();
        if (createAppointmentRequestDto.getPatientId() != null
                && !patientId.equals(createAppointmentRequestDto.getPatientId())) {
            throw new AccessDeniedException("Cannot create an appointment for another patient");
        }

        Assert.notNull(doctorId, "Doctor ID is required");
        Assert.notNull(createAppointmentRequestDto.getAppointmentTime(), "Appointment time is required");
        String reason = createAppointmentRequestDto.getReason();
        Assert.isTrue(reason == null || reason.length() <= 500, "Reason exceeds 500 characters");

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found with ID: " + patientId));
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new EntityNotFoundException("Doctor not found with ID: " + doctorId));
        Appointment appointment = Appointment.builder()
                .reason(reason)
                .appointmentTime(createAppointmentRequestDto.getAppointmentTime())
                .build();

        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        patient.getAppointments().add(appointment); // to maintain consistency

        appointment = appointmentRepository.save(appointment);
        return modelMapper.map(appointment, AppointmentResponseDto.class);
    }

    @Transactional
    @PreAuthorize("hasAuthority('appointment:write') or #doctorId == authentication.principal.id")
    public Appointment reAssignAppointmentToAnotherDoctor(Long appointmentId, Long doctorId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Appointment not found with ID: " + appointmentId));
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new EntityNotFoundException("Doctor not found with ID: " + doctorId));

        appointment.setDoctor(doctor); // this will automatically call the update, because it is dirty

        doctor.getAppointments().add(appointment); // just for bidirectional consistency

        return appointment;
    }

    @PreAuthorize("hasRole('ADMIN') OR (hasRole('DOCTOR') AND #doctorId == authentication.principal.id)")
    @Transactional
    public List<AppointmentResponseDto> getAllAppointmentsOfDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new EntityNotFoundException("Doctor not found with ID: " + doctorId));

        return doctor.getAppointments()
                .stream()
                .map(appointment -> modelMapper.map(appointment, AppointmentResponseDto.class))
                .collect(Collectors.toList());
    }
}

