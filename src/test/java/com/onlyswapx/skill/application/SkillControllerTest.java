package com.onlyswapx.skill.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onlyswapx.skill.domain.Skill;
import com.onlyswapx.skill.domain.SkillService;
import com.onlyswapx.skill.dto.SkillCreateRequest;
import com.onlyswapx.skill.dto.SkillDetailResponse;
import com.onlyswapx.skill.dto.SkillSummaryResponse;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SkillController.class)
@AutoConfigureMockMvc(addFilters = false)
class SkillControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean SkillService skillService;

    private SkillDetailResponse fakeSkillDetail() {
        return SkillDetailResponse.builder().id(1L).name("Java")
                .skillType(Skill.SkillType.OFFER).userId(1L).userName("Test").build();
    }

    private SkillSummaryResponse fakeSkillSummary() {
        return SkillSummaryResponse.builder().id(1L).name("Java")
                .skillType(Skill.SkillType.OFFER).build();
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 201 when skill created")
    void shouldReturn201WhenSkillCreated() throws Exception {
        when(skillService.create(eq("u@test.com"), any())).thenReturn(fakeSkillDetail());
        SkillCreateRequest req = new SkillCreateRequest();
        req.setName("Java"); req.setSkillType(Skill.SkillType.OFFER);

        mockMvc.perform(post("/api/v1/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Java"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return my skills when authenticated")
    void shouldReturnMySkillsWhenAuthenticated() throws Exception {
        when(skillService.getMySkills("u@test.com")).thenReturn(List.of(fakeSkillSummary()));
        mockMvc.perform(get("/api/v1/skills/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Java"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 204 when skill deleted")
    void shouldReturn204WhenSkillDeleted() throws Exception {
        doNothing().when(skillService).delete(1L, "u@test.com");
        mockMvc.perform(delete("/api/v1/skills/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 400 when skill name missing")
    void shouldReturn400WhenSkillNameMissing() throws Exception {
        mockMvc.perform(post("/api/v1/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillType\":\"OFFER\"}"))
                .andExpect(status().isBadRequest());
    }
}
