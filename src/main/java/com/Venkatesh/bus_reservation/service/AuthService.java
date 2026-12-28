package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.AuthResponse;
import com.Venkatesh.bus_reservation.dto.LoginRequest;
import com.Venkatesh.bus_reservation.dto.RegisterRequest;
import com.Venkatesh.bus_reservation.entity.User;
import com.Venkatesh.bus_reservation.exception.BadRequestException;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.repository.UserRepository;
import com.Venkatesh.bus_reservation.security.CustomUserDetailsService;
import com.Venkatesh.bus_reservation.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

        private final UserRepository userRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtUtil jwtUtil;
        private final AuthenticationManager authenticationManager;
        private final CustomUserDetailsService userDetailsService;

    public AuthResponse register(RegisterRequest request) {
        String cleanEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new ConflictException("Email already exists");
        }

        LocalDateTime now = LocalDateTime.now();
        User user = User.builder()
                .name(request.getName() != null ? request.getName().trim() : "")
                .email(cleanEmail)
                .phone(request.getPhone() != null ? request.getPhone().trim() : "")
                .password(passwordEncoder.encode(request.getPassword()))
                .role("ROLE_PASSENGER")
                .createdAt(now)
                .updatedAt(now)
                .build();

        User saved = userRepository.save(user);

        var userDetails = userDetailsService.loadUserByUsername(saved.getEmail());
        String token = jwtUtil.generateToken(userDetails, saved.getId(), saved.getRole());

        return AuthResponse.builder()
                .token(token)
                .role(saved.getRole())
                .build();
    }

        public AuthResponse login(LoginRequest request) {
                String cleanEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
                authenticationManager.authenticate(
                                new UsernamePasswordAuthenticationToken(
                                                cleanEmail,
                                                request.getPassword()));

        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));

                var userDetails = userDetailsService.loadUserByUsername(user.getEmail());
                String token = jwtUtil.generateToken(userDetails, user.getId(), user.getRole());

                return AuthResponse.builder()
                                .token(token)
                                .role(user.getRole())
                                .build();
        }
}
