package com.onlyswapx.credit.application;

import com.onlyswapx.credit.domain.CreditService;
import com.onlyswapx.credit.dto.CreditBalanceResponse;
import com.onlyswapx.credit.dto.CreditTransactionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/credits")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class CreditController {

    private final CreditService creditService;

    @GetMapping("/balance")
    public ResponseEntity<CreditBalanceResponse> getBalance(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(creditService.getBalance(userDetails.getUsername()));
    }

    @GetMapping("/history")
    public ResponseEntity<List<CreditTransactionResponse>> getHistory(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(creditService.getHistory(userDetails.getUsername()));
    }

    @PostMapping("/sessions/{sessionId}/confirm")
    public ResponseEntity<Void> confirm(@PathVariable Long sessionId, @AuthenticationPrincipal UserDetails userDetails) {
        creditService.confirmSession(sessionId, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }
}
