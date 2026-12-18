package com.Spring.hospitalManagement.repository;

import com.Spring.hospitalManagement.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    Optional<Appointment> findByIdAndPatientId(Long id, Long patientId);
}
