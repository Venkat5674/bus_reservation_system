package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.dto.*;
import com.Venkatesh.bus_reservation.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/api/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<UserResponseDTO>>> getAllUsers(Pageable pageable) {
        Page<UserResponseDTO> userPage = userService.getAllUsers(pageable);

        PageResponse<UserResponseDTO> pageResponse = PageResponse.<UserResponseDTO>builder()
                .content(userPage.getContent())
                .pageNumber(userPage.getNumber())
                .pageSize(userPage.getSize())
                .totalElements(userPage.getTotalElements())
                .totalPages(userPage.getTotalPages())
                .last(userPage.isLast())
                .build();

        return ResponseEntity.ok(ApiResponse.<PageResponse<UserResponseDTO>>builder()
                .success(true)
                .data(pageResponse)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/api/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponseDTO>> getUserById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.<UserResponseDTO>builder()
                .success(true)
                .data(userService.getUserById(id))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/api/profile")
    public ResponseEntity<ApiResponse<UserResponseDTO>> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.<UserResponseDTO>builder()
                .success(true)
                .data(userService.getProfile(authentication.getName()))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/api/profile")
    public ResponseEntity<ApiResponse<UserResponseDTO>> updateMyProfile(
            Authentication authentication,
            @RequestBody @Valid UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.<UserResponseDTO>builder()
                .success(true)
                .message("Profile updated successfully")
                .data(userService.updateProfile(authentication.getName(), request))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/api/profile/password")
    public ResponseEntity<ApiResponse<Void>> changeMyPassword(
            Authentication authentication,
            @RequestBody @Valid ChangePasswordRequest request) {
        userService.changePassword(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Password changed successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }
}
