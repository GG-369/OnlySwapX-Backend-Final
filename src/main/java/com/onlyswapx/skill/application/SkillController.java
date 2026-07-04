package com.onlyswapx.skill.application;

import com.onlyswapx.skill.domain.SkillService;
import com.onlyswapx.skill.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/skills")
@RequiredArgsConstructor
public class SkillController {

    private final SkillService skillService;

    @PostMapping
    public ResponseEntity<SkillDetailResponse> create(
            @Valid @RequestBody SkillCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(skillService.create(userDetails.getUsername(), request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SkillDetailResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(skillService.findById(id));
    }

    @GetMapping("/my")
    public ResponseEntity<List<SkillSummaryResponse>> getMySkills(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(skillService.getMySkills(userDetails.getUsername()));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<SkillSummaryResponse>> getSkillsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(skillService.getSkillsByUserId(userId));
    }

    @GetMapping
    public ResponseEntity<Page<SkillDetailResponse>> getAllSkills(@RequestParam(defaultValue = "0") int page,
                                                                  @RequestParam(defaultValue = "10") int size,
                                                                  @RequestParam(required = false) String skillType,
                                                                  @RequestParam(required = false) String category,
                                                                  @RequestParam(required = false) Long excludeUserId) {
        return ResponseEntity.ok(skillService.getAllSkills(page, size, skillType, category, excludeUserId));
    }

    @PostMapping("/discover-batch")
    public ResponseEntity<Map<Long, DiscoverSkillDetails>> getDiscoverBatch(
            @RequestBody DiscoverBatchRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(skillService.getDiscoverBatch(request.getSkillIds(), userDetails.getUsername()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SkillDetailResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody SkillUpdateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(skillService.update(id, userDetails.getUsername(), request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        skillService.delete(id, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }
}