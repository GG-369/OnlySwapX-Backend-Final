package com.onlyswapx.message.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.message.domain.MessageService;
import com.onlyswapx.message.dto.MessageRequest;
import com.onlyswapx.message.dto.MessageResponse;
import com.onlyswapx.message.domain.Message;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MessageController.class)
@AutoConfigureMockMvc(addFilters = false)
class MessageControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean MessageService messageService;

    private MessageResponse fakeMessage() {
        return MessageResponse.builder()
                .id(1L).exchangeId(1L).senderId(1L)
                .senderName("Test").content("Hello!")
                .messageType(Message.MessageType.TEXT)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 201 when message sent")
    void shouldReturn201WhenMessageSent() throws Exception {
        when(messageService.send(eq("u@test.com"), any())).thenReturn(fakeMessage());

        MessageRequest req = new MessageRequest();
        req.setExchangeId(1L);
        req.setContent("Hello!");
        req.setMessageType("TEXT");

        mockMvc.perform(post("/api/v1/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Hello!"))
                .andExpect(jsonPath("$.exchangeId").value(1));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 200 with message list when exchange exists")
    void shouldReturn200WithMessageListWhenExchangeExists() throws Exception {
        when(messageService.getByExchange(1L)).thenReturn(List.of(fakeMessage()));

        mockMvc.perform(get("/api/v1/messages/exchange/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Hello!"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 404 when exchange not found")
    void shouldReturn404WhenExchangeNotFound() throws Exception {
        when(messageService.getByExchange(99L))
                .thenThrow(new ResourceNotFoundException("Exchange", 99L));

        mockMvc.perform(get("/api/v1/messages/exchange/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 400 when content is missing")
    void shouldReturn400WhenContentIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exchangeId\":1}"))
                .andExpect(status().isBadRequest());
    }
}