package com.wallet.wallet.service;

import com.wallet.wallet.dto.CreateWalletRequest;
import com.wallet.wallet.dto.DepositRequest;
import com.wallet.wallet.dto.WalletResponse;
import com.wallet.wallet.dto.DebitRequest;
import com.wallet.wallet.entity.Wallet;
import com.wallet.wallet.repository.WalletRepository;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class WalletService {

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public WalletResponse createWallet(CreateWalletRequest request) {

        if (request.getUserId() == null) {
            throw new IllegalArgumentException("User ID is required");
        }

        if (request.getCurrency() == null ||
                request.getCurrency().isBlank()) {
            throw new IllegalArgumentException("Currency is required");
        }

        if (walletRepository.existsByUserId(request.getUserId())) {
            throw new IllegalArgumentException(
                    "Wallet already exists for this user"
            );
        }

        Wallet wallet = new Wallet();

        wallet.setUserId(request.getUserId());
        wallet.setBalance(BigDecimal.ZERO);
        wallet.setCurrency(request.getCurrency().toUpperCase());
        wallet.setStatus("ACTIVE");
        wallet.setCreatedAt(LocalDateTime.now());

        Wallet savedWallet = walletRepository.save(wallet);

        return convertToResponse(savedWallet);
    }

    public WalletResponse getWallet(Long userId) {

        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found for user: " + userId
                        ));

        return convertToResponse(wallet);
    }
    public WalletResponse getWalletByWalletId(Long walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found: " + walletId));

        return convertToResponse(wallet);
    }

    public BigDecimal getBalance(Long userId) {

        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found for user: " + userId
                        ));

        return wallet.getBalance();
    }

    public WalletResponse deposit(
            Long userId,
            DepositRequest request) {

        validateAmount(request.getAmount(), "Deposit amount");

        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found for user: " + userId
                        ));

        validateActiveWallet(wallet);

        wallet.setBalance(
                wallet.getBalance().add(request.getAmount())
        );

        Wallet updatedWallet = walletRepository.save(wallet);

        return convertToResponse(updatedWallet);
    }

    public WalletResponse debit(
            Long userId,
            DebitRequest request) {

        validateAmount(request.getAmount(), "Amount");

        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found for user: " + userId
                        ));

        validateActiveWallet(wallet);

        debitWallet(wallet, request.getAmount());

        Wallet savedWallet = walletRepository.save(wallet);

        return convertToResponse(savedWallet);
    }

    /*
     * ============================================================
     * INTERNAL WALLET-ID BASED OPERATIONS
     * Used by Transaction Service.
     * ============================================================
     */

    public WalletResponse debitByWalletId(
            Long walletId,
            DebitRequest request) {

        validateAmount(request.getAmount(), "Amount");

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found: " + walletId
                        ));

        validateActiveWallet(wallet);

        debitWallet(wallet, request.getAmount());

        Wallet savedWallet = walletRepository.save(wallet);

        return convertToResponse(savedWallet);
    }

    public WalletResponse creditByWalletId(
            Long walletId,
            DepositRequest request) {

        validateAmount(request.getAmount(), "Credit amount");

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found: " + walletId
                        ));

        validateActiveWallet(wallet);

        wallet.setBalance(
                wallet.getBalance().add(request.getAmount())
        );

        Wallet savedWallet = walletRepository.save(wallet);

        return convertToResponse(savedWallet);
    }

    private void debitWallet(
            Wallet wallet,
            BigDecimal amount) {

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient balance"
            );
        }

        wallet.setBalance(
                wallet.getBalance().subtract(amount)
        );
    }

    private void validateActiveWallet(Wallet wallet) {

        if (!"ACTIVE".equalsIgnoreCase(wallet.getStatus())) {
            throw new IllegalArgumentException(
                    "Wallet is not active"
            );
        }
    }

    private void validateAmount(
            BigDecimal amount,
            String fieldName) {

        if (amount == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    private WalletResponse convertToResponse(Wallet wallet) {

        return new WalletResponse(
                wallet.getId(),
                wallet.getUserId(),
                wallet.getBalance(),
                wallet.getCurrency(),
                wallet.getStatus(),
                wallet.getCreatedAt()
        );
    }
}