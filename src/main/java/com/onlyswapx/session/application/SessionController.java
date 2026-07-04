package com.onlyswapx.session.application;

import com.onlyswapx.session.domain.SessionService;
import com.onlyswapx.session.dto.SessionCreateRequest;
import com.onlyswapx.session.dto.SessionDetailResponse;
import com.onlyswapx.session.dto.SessionSummaryResponse;
import com.onlyswapx.session.dto.SessionUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class SessionController {
    private final SessionService sessionService;

    @PostMapping
    public ResponseEntity<SessionDetailResponse> create(
            @Valid @RequestBody SessionCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.create(request, userDetails.getUsername()));
    }

    @GetMapping("/suggested-credits")
    public ResponseEntity<Map<String, Integer>> getSuggestedCredits(@RequestParam Long skillId) {
        int credits = sessionService.calculateSuggestedCredits(skillId);
        return ResponseEntity.ok(Map.of("suggestedCredits", credits));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SessionDetailResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(sessionService.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<SessionSummaryResponse>> getMySessions(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(sessionService.getMySessions(userDetails.getUsername()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SessionDetailResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody SessionUpdateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(sessionService.update(id, userDetails.getUsername(), request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<SessionDetailResponse> cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(sessionService.cancel(id, userDetails.getUsername()));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<SessionDetailResponse> acceptSession(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(sessionService.acceptSession(id, userDetails.getUsername()));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<SessionDetailResponse> rejectSession(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(sessionService.rejectSession(id, userDetails.getUsername()));
    }
}
