package com.onlyswapx.auth.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onlyswapx.auth.domain.AuthService;
import com.onlyswapx.auth.dto.SignInRequest;
import com.onlyswapx.auth.dto.SignUpRequest;
import com.onlyswapx.auth.dto.TokenResponse;
import com.onlyswapx.exceptions.DuplicateResourceException;
import com.onlyswapx.exceptions.UnauthorizedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired MockMvc mockMvc;

    @Autowired ObjectMapper objectMapper;

    @MockitoBean AuthService authService;

    private TokenResponse fakeToken() {
        return TokenResponse.builder().token("jwt.token")
                .email("u@test.com").fullName("Test").role("USER").creditsBalance(10).build();
    }

    @Test
    @DisplayName("Should return 201 when sign up succeeds")
    void shouldReturn201WhenSignUpSucceeds() throws Exception {
        when(authService.signUp(any())).thenReturn(fakeToken());
        SignUpRequest req = new SignUpRequest();
        req.setEmail("u@test.com"); req.setPassword("password123"); req.setFullName("Test");
        req.setUniversity("UTEC"); req.setCareer("Systems Eng.");

        mockMvc.perform(post("/api/v1/auth/sign-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt.token"))
                .andExpect(jsonPath("$.email").value("u@test.com"));
    }

    @Test
    @DisplayName("Should return 409 when email already registered")
    void shouldReturn409WhenEmailAlreadyRegistered() throws Exception {
        when(authService.signUp(any())).thenThrow(new DuplicateResourceException("Email already registered"));
        SignUpRequest req = new SignUpRequest();
        req.setEmail("dup@test.com"); req.setPassword("password123"); req.setFullName("Dup");
        req.setUniversity("UTEC"); req.setCareer("Systems Eng.");

        mockMvc.perform(post("/api/v1/auth/sign-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Should return 200 when sign in succeeds")
    void shouldReturn200WhenSignInSucceeds() throws Exception {
        when(authService.signIn(any())).thenReturn(fakeToken());
        SignInRequest req = new SignInRequest();
        req.setEmail("u@test.com"); req.setPassword("password123");

        mockMvc.perform(post("/api/v1/auth/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    @Test
    @DisplayName("Should return 401 when credentials invalid")
    void shouldReturn401WhenCredentialsInvalid() throws Exception {
        when(authService.signIn(any())).thenThrow(new UnauthorizedException("Invalid credentials"));
        SignInRequest req = new SignInRequest();
        req.setEmail("bad@test.com"); req.setPassword("wrong");

        mockMvc.perform(post("/api/v1/auth/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 400 when sign up missing fields")
    void shouldReturn400WhenSignUpMissingFields() throws Exception {
        mockMvc.perform(post("/api/v1/auth/sign-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}