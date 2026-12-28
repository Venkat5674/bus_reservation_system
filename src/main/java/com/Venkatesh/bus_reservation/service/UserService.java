package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.ChangePasswordRequest;
import com.Venkatesh.bus_reservation.dto.UpdateProfileRequest;
import com.Venkatesh.bus_reservation.dto.UserResponseDTO;
import com.Venkatesh.bus_reservation.entity.User;
import com.Venkatesh.bus_reservation.exception.BadRequestException;
import com.Venkatesh.bus_reservation.exception.ResourceNotFoundException;
import com.Venkatesh.bus_reservation.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User getByEmailOrThrow(String email) {
        String clean = email != null ? email.trim().toLowerCase() : "";
        return userRepository.findByEmail(clean)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public UserResponseDTO getProfile(String email) {
        return mapToDTO(getByEmailOrThrow(email));
    }

    public UserResponseDTO updateProfile(String email, UpdateProfileRequest request) {
        User user = getByEmailOrThrow(email);
        user.setName(request.getName().trim());
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : "");
        user.setUpdatedAt(LocalDateTime.now());
        return mapToDTO(userRepository.save(user));
    }

    public void changePassword(String email, ChangePasswordRequest request) {
        User user = getByEmailOrThrow(email);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }

    public Page<UserResponseDTO> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::mapToDTO);
    }

    public UserResponseDTO getUserById(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return mapToDTO(user);
    }

    public UserResponseDTO mapToDTO(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
