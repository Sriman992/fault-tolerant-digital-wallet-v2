package com.wallet.wallet.controller;

import com.wallet.wallet.dto.CreateWalletRequest;
import com.wallet.wallet.dto.DepositRequest;
import com.wallet.wallet.dto.DebitRequest;
import com.wallet.wallet.dto.WalletResponse;
import com.wallet.wallet.service.WalletService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/wallet")
public class WalletController {

    private final WalletService walletService;

    @Value("${wallet.internal.service-secret}")
    private String internalServiceSecret;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    // ============================================================
    // USER-BASED OPERATIONS
    // ============================================================

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(
            @RequestBody CreateWalletRequest request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        // Ignore any userId supplied by the client.
        request.setUserId(userId);

        WalletResponse response =
                walletService.createWallet(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/debit")
    public ResponseEntity<WalletResponse> debit(
            @RequestParam Long userId,
            @RequestBody DebitRequest request) {

        WalletResponse response =
                walletService.debit(userId, request);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<WalletResponse> getWallet(
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        WalletResponse response =
                walletService.getWallet(userId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/balance")
    public ResponseEntity<BigDecimal> getBalance(
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        BigDecimal balance =
                walletService.getBalance(userId);

        return ResponseEntity.ok(balance);
    }

    @PostMapping("/deposit")
    public ResponseEntity<WalletResponse> deposit(
            @RequestBody DepositRequest request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        WalletResponse response =
                walletService.deposit(userId, request);

        return ResponseEntity.ok(response);
    }

    // ============================================================
    // TRANSACTION SERVICE OPERATIONS
    // ============================================================

    @GetMapping("/{walletId}")
    public ResponseEntity<WalletResponse> getWalletByWalletId(
            @PathVariable Long walletId,
            @RequestHeader(
                    value = "X-Internal-Service",
                    required = false
            ) String internalService) {

        validateInternalService(internalService);

        WalletResponse response =
                walletService.getWalletByWalletId(walletId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{walletId}/debit")
    public ResponseEntity<WalletResponse> debitByWalletId(
            @PathVariable Long walletId,
            @RequestBody DebitRequest request,
            @RequestHeader(
                    value = "X-Internal-Service",
                    required = false
            ) String internalService) {

        validateInternalService(internalService);

        WalletResponse response =
                walletService.debitByWalletId(walletId, request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{walletId}/credit")
    public ResponseEntity<WalletResponse> creditByWalletId(
            @PathVariable Long walletId,
            @RequestBody DepositRequest request,
            @RequestHeader(
                    value = "X-Internal-Service",
                    required = false
            ) String internalService) {

        validateInternalService(internalService);

        WalletResponse response =
                walletService.creditByWalletId(walletId, request);

        return ResponseEntity.ok(response);
    }

    // ============================================================
    // INTERNAL SERVICE VALIDATION
    // ============================================================

    private void validateInternalService(String internalService) {

        if (!internalServiceSecret.equals(internalService)) {
            throw new IllegalArgumentException(
                    "Unauthorized internal service request"
            );
        }
    }

    // ============================================================
    // JWT USER ID
    // ============================================================

    private Long getAuthenticatedUserId(
            Authentication authentication) {

        Object principal = authentication.getPrincipal();

        if (principal instanceof Number number) {
            return number.longValue();
        }

        throw new IllegalArgumentException(
                "Authenticated user ID is invalid"
        );
    }
}