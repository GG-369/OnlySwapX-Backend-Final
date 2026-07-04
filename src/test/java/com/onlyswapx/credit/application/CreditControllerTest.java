package com.onlyswapx.credit.application;

import com.onlyswapx.credit.domain.CreditService;
import com.onlyswapx.credit.dto.CreditBalanceResponse;
import com.onlyswapx.exceptions.ForbiddenOperationException;
import com.onlyswapx.exceptions.InsufficientCreditsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CreditController.class)
@AutoConfigureMockMvc(addFilters = false)
class CreditControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean CreditService creditService;

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 200 with balance when user authenticated")
    void shouldReturn200WithBalanceWhenUserAuthenticated() throws Exception {
        when(creditService.getBalance("u@test.com"))
                .thenReturn(CreditBalanceResponse.builder().userId(1L).balance(10).build());

        mockMvc.perform(get("/api/v1/credits/balance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(10))
                .andExpect(jsonPath("$.userId").value(1));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 204 when session confirmed successfully")
    void shouldReturn204WhenSessionConfirmedSuccessfully() throws Exception {
        doNothing().when(creditService).confirmSession(1L, "u@test.com");

        mockMvc.perform(post("/api/v1/credits/sessions/1/confirm"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 403 when user is not participant")
    void shouldReturn403WhenUserIsNotParticipant() throws Exception {
        doThrow(new ForbiddenOperationException("Not a participant in this session"))
                .when(creditService).confirmSession(1L, "u@test.com");

        mockMvc.perform(post("/api/v1/credits/sessions/1/confirm"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Not a participant in this session"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 422 when insufficient credits")
    void shouldReturn422WhenInsufficientCredits() throws Exception {
        doThrow(new InsufficientCreditsException(5, 2))
                .when(creditService).confirmSession(2L, "u@test.com");

        mockMvc.perform(post("/api/v1/credits/sessions/2/confirm"))
                .andExpect(status().isUnprocessableEntity());
    }
}