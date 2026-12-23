package com.ibpa.auth.service;

import com.ibpa.auth.dto.LoginRequest;
import com.ibpa.auth.dto.RefreshRequest;
import com.ibpa.auth.dto.RegisterRequest;
import com.ibpa.auth.entity.RefreshToken;
import com.ibpa.auth.entity.User;
import com.ibpa.auth.repository.RefreshTokenRepository;
import com.ibpa.auth.repository.UserRepository;
import com.ibpa.auth.util.JwtUtil;
import com.ibpa.common.exception.ConflictException;
import com.ibpa.common.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                jwtUtil,
                passwordEncoder,
                7
        );
    }

    @Test
    void register_withValidData_createsUser() {
        RegisterRequest request = new RegisterRequest("test@example.com", "password", "Test User");

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("hashed");
        when(jwtUtil.generateAccessToken(any(), any(), any())).thenReturn("access-token");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = authService.register(request);

        assertNotNull(response.accessToken());
        assertNotNull(response.refreshToken());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_withExistingEmail_throwsException() {
        RegisterRequest request = new RegisterRequest("existing@example.com", "password", "Test");
        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_withValidCredentials_returnsToken() {
        LoginRequest request = new LoginRequest("test@example.com", "password");
        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash("hashed");
        user.setRole(User.Role.VIEWER);

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.password(), user.getPasswordHash())).thenReturn(true);
        when(jwtUtil.generateAccessToken(any(), any(), any())).thenReturn("access-token");
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = authService.login(request);

        assertNotNull(response.accessToken());
        verify(userRepository).save(user);
    }

    @Test
    void login_withInvalidPassword_throwsException() {
        LoginRequest request = new LoginRequest("test@example.com", "wrong");
        User user = new User();
        user.setPasswordHash("hashed");

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.password(), user.getPasswordHash())).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> authService.login(request));
    }

    @Test
    void login_withDisabledAccount_throwsException() {
        LoginRequest request = new LoginRequest("test@example.com", "password");
        User user = new User();
        user.setPasswordHash("hashed");
        user.setIsActive(false);

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));

        assertThrows(UnauthorizedException.class, () -> authService.login(request));
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void refresh_withValidToken_revokesOldTokenAndIssuesNewOne() {
        RefreshRequest request = new RefreshRequest("old-refresh-token");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("test@example.com");
        user.setDisplayName("Test User");
        user.setRole(User.Role.VIEWER);
        user.setIsActive(true);

        RefreshToken stored = new RefreshToken();
        stored.setUser(user);
        stored.setToken("old-refresh-token");
        stored.setExpiresAt(Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByToken("old-refresh-token")).thenReturn(Optional.of(stored));
        when(jwtUtil.generateAccessToken(any(), any(), any())).thenReturn("new-access-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = authService.refresh(request);

        assertNotNull(stored.getRevokedAt());
        assertNotNull(response.refreshToken());
        assertNotEquals("old-refresh-token", response.refreshToken());
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }
}
