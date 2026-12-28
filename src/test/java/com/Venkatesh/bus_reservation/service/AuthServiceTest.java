package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.AuthResponse;
import com.Venkatesh.bus_reservation.dto.LoginRequest;
import com.Venkatesh.bus_reservation.dto.RegisterRequest;
import com.Venkatesh.bus_reservation.entity.User;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.repository.UserRepository;
import com.Venkatesh.bus_reservation.security.CustomUserDetailsService;
import com.Venkatesh.bus_reservation.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id("user-1")
                .name("John Doe")
                .email("john@example.com")
                .password("encodedPassword")
                .role("ROLE_PASSENGER")
                .build();

        userDetails = new org.springframework.security.core.userdetails.User(
                sampleUser.getEmail(),
                sampleUser.getPassword(),
                Collections.emptyList()
        );
    }

    @Test
    void register_Success_AssignsPassengerRole() {
        RegisterRequest request = RegisterRequest.builder()
                .name("John Doe")
                .email("John@Example.com")
                .password("Password123")
                .build();

        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId("user-1");
            return u;
        });
        when(userDetailsService.loadUserByUsername("john@example.com")).thenReturn(userDetails);
        when(jwtUtil.generateToken(any(), eq("user-1"), eq("ROLE_PASSENGER"))).thenReturn("mockJwtToken");

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("mockJwtToken", response.getToken());
        assertEquals("ROLE_PASSENGER", response.getRole());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_DuplicateEmail_ThrowsConflictException() {
        RegisterRequest request = RegisterRequest.builder()
                .name("John Doe")
                .email("john@example.com")
                .password("Password123")
                .build();

        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_Success() {
        LoginRequest request = LoginRequest.builder()
                .email("john@example.com")
                .password("Password123")
                .build();

        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(userDetailsService.loadUserByUsername("john@example.com")).thenReturn(userDetails);
        when(jwtUtil.generateToken(any(), eq("user-1"), eq("ROLE_PASSENGER"))).thenReturn("loginJwtToken");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("loginJwtToken", response.getToken());
        assertEquals("ROLE_PASSENGER", response.getRole());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }
}
