package com.onlyswapx.skill.application;

import com.onlyswapx.skill.domain.MatchingService;
import com.onlyswapx.skill.domain.SkillService;
import com.onlyswapx.skill.dto.MatchSuggestedResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/matches")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class MatchController {
    private final MatchingService matchingService;
    private final SkillService skillService;

    @GetMapping("/suggested")
    public ResponseEntity<java.util.List<MatchSuggestedResponse>> getSuggested(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(matchingService.getSuggested(userDetails.getUsername()));
    }

    @PostMapping("/backfill")
    public ResponseEntity<Map<String, Object>> backfill(
            @AuthenticationPrincipal UserDetails userDetails) {
        int count = skillService.backfillEmbeddings();
        return ResponseEntity.ok(Map.of(
                "message", "Backfill triggered for " + count + " skills",
                "skillsQueued", count
        ));
    }
}
