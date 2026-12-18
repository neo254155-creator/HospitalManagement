package com.Spring.hospitalManagement.dto;

import com.Spring.hospitalManagement.entity.type.BloodGroupType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

@Data
public class PatientResponseDto implements Serializable {
    private Long id;
    private String name;
    private String gender;
    private LocalDate birthDate;
    private BloodGroupType bloodGroup;
}

