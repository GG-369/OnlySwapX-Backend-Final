package com.onlyswapx.exchange.application;

import com.onlyswapx.exchange.domain.ExchangeService;
import com.onlyswapx.exchange.dto.ExchangeCreateRequest;
import com.onlyswapx.exchange.dto.ExchangeDetailResponse;
import com.onlyswapx.exchange.dto.ExchangeSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/exchanges")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ExchangeController {
    private final ExchangeService exchangeService;

    @PostMapping
    public ResponseEntity<ExchangeDetailResponse> create(
            @Valid @RequestBody ExchangeCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(exchangeService.create(userDetails.getUsername(), request));
    }

    @GetMapping
    public ResponseEntity<Page<ExchangeSummaryResponse>> getMyExchanges(
            @PageableDefault(size = 10) Pageable pageable,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(exchangeService.getMyExchanges(userDetails.getUsername(), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExchangeDetailResponse> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(exchangeService.getById(id, userDetails.getUsername()));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<ExchangeDetailResponse> accept(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(exchangeService.accept(id, userDetails.getUsername()));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ExchangeDetailResponse> reject(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(exchangeService.reject(id, userDetails.getUsername()));
    }

    @PostMapping("/{id}/end")
    public ResponseEntity<ExchangeDetailResponse> end(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(exchangeService.end(id, userDetails.getUsername()));
    }

    @GetMapping("/check")
    public ResponseEntity<java.util.Map<String, Object>> checkExisting(
            @RequestParam Long receiverId,
            @RequestParam Long skillId,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(exchangeService.checkExisting(userDetails.getUsername(), receiverId, skillId));
    }
}
