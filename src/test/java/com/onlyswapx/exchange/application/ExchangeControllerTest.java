package com.onlyswapx.exchange.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.domain.ExchangeService;
import com.onlyswapx.exchange.dto.ExchangeCreateRequest;
import com.onlyswapx.exchange.dto.ExchangeDetailResponse;
import com.onlyswapx.exchange.dto.ExchangeSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ExchangeController.class)
@AutoConfigureMockMvc(addFilters = false)
class ExchangeControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean ExchangeService exchangeService;

    private ExchangeDetailResponse fakeExchangeDetail() {
        return ExchangeDetailResponse.builder().id(1L).requesterId(1L)
                .receiverId(2L).status(ExchangeRequest.ExchangeStatus.PENDING).build();
    }

    private ExchangeSummaryResponse fakeExchangeSummary() {
        return ExchangeSummaryResponse.builder().id(1L)
                .status("PENDING").build();
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 201 when exchange created")
    void shouldReturn201WhenExchangeCreated() throws Exception {
        when(exchangeService.create(eq("u@test.com"), any())).thenReturn(fakeExchangeDetail());
        ExchangeCreateRequest req = new ExchangeCreateRequest();
        req.setReceiverId(2L); req.setSkillId(99L); req.setMessage("Hello");

        mockMvc.perform(post("/api/v1/exchanges")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return exchange list when authenticated")
    void shouldReturnExchangeListWhenAuthenticated() throws Exception {
        Page<ExchangeSummaryResponse> page = new PageImpl<>(List.of(fakeExchangeSummary()));
        when(exchangeService.getMyExchanges(eq("u@test.com"), any(PageRequest.class))).thenReturn(page);
        mockMvc.perform(get("/api/v1/exchanges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 400 when receiver ID missing")
    void shouldReturn400WhenReceiverIdMissing() throws Exception {
        mockMvc.perform(post("/api/v1/exchanges")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 200 when exchange ended")
    void shouldReturn200WhenExchangeEnded() throws Exception {
        ExchangeDetailResponse ended = ExchangeDetailResponse.builder()
                .id(1L).requesterId(1L).receiverId(2L)
                .status(ExchangeRequest.ExchangeStatus.ENDED).build();
        when(exchangeService.end(eq(1L), eq("u@test.com"))).thenReturn(ended);

        mockMvc.perform(post("/api/v1/exchanges/1/end"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENDED"));
    }
}