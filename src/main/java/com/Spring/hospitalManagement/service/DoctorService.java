package com.Spring.hospitalManagement.service;

import com.Spring.hospitalManagement.dto.DoctorResponseDto;
import com.Spring.hospitalManagement.dto.OnboardDoctorRequestDto;
import com.Spring.hospitalManagement.entity.Doctor;
import com.Spring.hospitalManagement.entity.User;
import com.Spring.hospitalManagement.entity.type.RoleType;
import com.Spring.hospitalManagement.repository.DoctorRepository;
import com.Spring.hospitalManagement.repository.UserRepository;
import jakarta.transaction.Transactional;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.util.Assert;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final ModelMapper modelMapper;
    private final UserRepository userRepository;

    public List<DoctorResponseDto> getAllDoctors() {
        return doctorRepository.findAll()
                .stream()
                .map(doctor -> modelMapper.map(doctor, DoctorResponseDto.class))
                .collect(Collectors.toList());
    }


    @Transactional
    public DoctorResponseDto onBoardNewDoctor(OnboardDoctorRequestDto onBoardDoctorRequestDto) {
        Long userId = onBoardDoctorRequestDto.getUserId();
        String name = onBoardDoctorRequestDto.getName();
        String specialization = onBoardDoctorRequestDto.getSpecialization();
        Assert.notNull(userId, "User ID is required");
        Assert.hasText(name, "Doctor name is required");
        Assert.isTrue(name.length() <= 100, "Doctor name exceeds 100 characters");
        Assert.isTrue(specialization == null || specialization.length() <= 100, "Specialization exceeds 100 characters");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + userId));

        if(doctorRepository.existsById(userId)) {
            throw new IllegalArgumentException("Already a doctor");
        }

        Doctor doctor = Doctor.builder()
                .name(name)
                .specialization(specialization)
                .user(user)
                .build();

        user.getRoles().add(RoleType.DOCTOR);

        return modelMapper.map(doctorRepository.save(doctor), DoctorResponseDto.class);
    }
}

