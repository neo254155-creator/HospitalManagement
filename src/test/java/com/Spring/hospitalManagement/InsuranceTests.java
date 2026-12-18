package com.Spring.hospitalManagement;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.Spring.hospitalManagement.entity.Appointment;
import com.Spring.hospitalManagement.entity.Insurance;
import com.Spring.hospitalManagement.entity.Patient;
import com.Spring.hospitalManagement.service.AppointmentService;
import com.Spring.hospitalManagement.service.InsuranceService;
import com.Spring.hospitalManagement.security.AuthService;
import com.Spring.hospitalManagement.dto.SignUpRequestDto;
import jakarta.transaction.Transactional;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@SpringBootTest
public class InsuranceTests {

    @Autowired
    private InsuranceService insuranceService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AuthService authService;

    @Test
    @Transactional
    public void testInsurance() {
        Insurance insurance = Insurance.builder()
                .policyNumber("HDFC_1234")
                .provider("HDFC")
                .validUntil(LocalDate.of(2030, 12, 12))
                .build();

        Long patientId = authService.signup(new SignUpRequestDto("insurance@example.test",
                "test-password", "Insurance Patient", java.util.Set.of())).getId();
        Patient patient = insuranceService.assignInsuranceToPatient(insurance, patientId);
        assertEquals("HDFC_1234", patient.getInsurance().getPolicyNumber());

        var newPatient = insuranceService.disaccociateInsuranceFromPatient(patient.getId());

        assertNull(newPatient.getInsurance());
    }


    @Test
    public void testCreateAppointment() {
        Appointment appointment = Appointment.builder()
                .appointmentTime(LocalDateTime.of(2025, 11, 1, 14, 0, 0))
                .reason("Cancer")
                .build();

//        var newAppointment = appointmentService.createNewAppointment(appointment, 1L, 2L);

//        System.out.println(newAppointment);

//        var updatedAppointment = appointmentService.reAssignAppointmentToAnotherDoctor(newAppointment.getId(), 3L);

//        System.out.println(updatedAppointment);
    }
}












