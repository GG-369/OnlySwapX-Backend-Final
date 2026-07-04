package com.onlyswapx.session.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onlyswapx.exceptions.InvalidOperationException;
import com.onlyswapx.session.domain.Session;
import com.onlyswapx.session.domain.SessionService;
import com.onlyswapx.session.dto.SessionCreateRequest;
import com.onlyswapx.session.dto.SessionDetailResponse;
import com.onlyswapx.session.dto.SessionSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SessionController.class)
@AutoConfigureMockMvc(addFilters = false)
class SessionControllerTest {

    @Autowired MockMvc mockMvc;

    @Autowired ObjectMapper objectMapper;

    @MockitoBean SessionService sessionService;

    private SessionDetailResponse fakeSessionDetail() {
        return SessionDetailResponse.builder().id(1L).topic("Java").creditsAmount(5)
                .status(Session.SessionStatus.SCHEDULED).build();
    }

    private SessionSummaryResponse fakeSessionSummary() {
        return SessionSummaryResponse.builder().id(1L).topic("Java").creditsAmount(5)
                .status(Session.SessionStatus.SCHEDULED).build();
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 201 when session created")
    void shouldReturn201WhenSessionCreated() throws Exception {
        when(sessionService.create(any(), any())).thenReturn(fakeSessionDetail());
        SessionCreateRequest req = new SessionCreateRequest();
        req.setExchangeId(1L); req.setTeacherId(1L); req.setStudentId(2L);
        req.setTopic("Java"); req.setScheduledAt(LocalDateTime.now().plusDays(1));
        req.setCreditsAmount(5);

        mockMvc.perform(post("/api/v1/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topic").value("Java"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return session list when authenticated")
    void shouldReturnSessionListWhenAuthenticated() throws Exception {
        when(sessionService.getMySessions("u@test.com")).thenReturn(List.of(fakeSessionSummary()));
        mockMvc.perform(get("/api/v1/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("SCHEDULED"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 400 when exchange not accepted")
    void shouldReturn400WhenExchangeNotAccepted() throws Exception {
        when(sessionService.create(any(), any()))
                .thenThrow(new InvalidOperationException("Exchange must be ACCEPTED"));
        SessionCreateRequest req = new SessionCreateRequest();
        req.setExchangeId(1L); req.setTeacherId(1L); req.setStudentId(2L);
        req.setTopic("Java"); req.setScheduledAt(LocalDateTime.now().plusDays(1));
        req.setCreditsAmount(5);

        mockMvc.perform(post("/api/v1/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Exchange must be ACCEPTED"));
    }
}
