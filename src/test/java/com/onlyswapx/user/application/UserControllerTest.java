package com.onlyswapx.user.application;

import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.user.domain.UserService;
import com.onlyswapx.user.dto.UserDetailResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean UserService userService;

    private UserDetailResponse fakeUser() {
        return UserDetailResponse.builder().id(1L).email("u@test.com")
                .fullName("Test").creditsBalance(10).role("USER").build();
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return current user when authenticated")
    void shouldReturnCurrentUserWhenAuthenticated() throws Exception {
        when(userService.findByEmail("u@test.com")).thenReturn(fakeUser());
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("u@test.com"));
    }

    @Test
    @DisplayName("Should return user when ID exists")
    void shouldReturnUserWhenIdExists() throws Exception {
        when(userService.findById(1L)).thenReturn(fakeUser());
        mockMvc.perform(get("/api/v1/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("Should return 404 when user ID not found")
    void shouldReturn404WhenUserIdNotFound() throws Exception {
        when(userService.findById(99L)).thenThrow(new ResourceNotFoundException("User", 99L));
        mockMvc.perform(get("/api/v1/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
