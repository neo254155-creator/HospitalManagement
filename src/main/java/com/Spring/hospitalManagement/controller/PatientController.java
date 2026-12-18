package com.Spring.hospitalManagement.controller;

import com.Spring.hospitalManagement.dto.AppointmentResponseDto;
import com.Spring.hospitalManagement.dto.CreateAppointmentRequestDto;
import com.Spring.hospitalManagement.dto.PatientResponseDto;
import com.Spring.hospitalManagement.entity.User;
import com.Spring.hospitalManagement.service.AppointmentService;
import com.Spring.hospitalManagement.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;
    private final AppointmentService appointmentService;

    @PostMapping("/appointments")
    public ResponseEntity<AppointmentResponseDto> createNewAppointment(@RequestBody CreateAppointmentRequestDto createAppointmentRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.createNewAppointment(createAppointmentRequestDto));
    }

    @GetMapping("/appointments/{appointmentId}")
    public ResponseEntity<AppointmentResponseDto> getAppointmentById(
            @PathVariable Long appointmentId, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(appointmentService.getAppointmentById(appointmentId, user.getId()));
    }

    @GetMapping("/profile")
    public ResponseEntity<PatientResponseDto> getPatientProfile(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(patientService.getPatientById(user.getId()));
    }

}

