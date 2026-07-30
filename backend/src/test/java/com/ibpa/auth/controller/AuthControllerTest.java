package com.ibpa.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.auth.dto.AuthResponse;
import com.ibpa.auth.dto.LoginRequest;
import com.ibpa.auth.dto.RegisterRequest;
import com.ibpa.auth.dto.UserDto;
import com.ibpa.auth.filter.JwtAuthenticationFilter;
import com.ibpa.auth.service.AuthService;
import com.ibpa.common.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
        classes = {JwtAuthenticationFilter.class, SecurityConfig.class}),
    excludeAutoConfiguration = {
        org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
    })
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @Test
    void register_withValidData_returnsAuthResponse() throws Exception {
        RegisterRequest request = new RegisterRequest("test@example.com", "password", "Test User");
        UserDto user = new UserDto(UUID.randomUUID(), "test@example.com", "Test User", "VIEWER");
        AuthResponse response = new AuthResponse("access-token", "refresh-token", user);

        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.user.email").value("test@example.com"));
    }

    @Test
    void login_withValidCredentials_returnsAuthResponse() throws Exception {
        LoginRequest request = new LoginRequest("test@example.com", "password");
        UserDto user = new UserDto(UUID.randomUUID(), "test@example.com", "Test User", "VIEWER");
        AuthResponse response = new AuthResponse("access-token", "refresh-token", user);

        when(authService.login(any(LoginRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists());
    }
}
