package com.wallet.transaction.controller;

import com.wallet.transaction.dto.SendMoneyRequest;
import com.wallet.transaction.dto.TransactionResponse;
import com.wallet.transaction.service.TransactionService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/send")
    public ResponseEntity<TransactionResponse> sendMoney(
            @RequestParam Long senderWalletId,
            @RequestBody SendMoneyRequest request,
            @RequestHeader("Authorization") String authorizationHeader) {

        TransactionResponse response =
                transactionService.sendMoney(
                        senderWalletId,
                        request,
                        authorizationHeader);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getTransactions(
            @RequestParam Long walletId) {

        return ResponseEntity.ok(
                transactionService.getTransactions(walletId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransaction(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                transactionService.getTransaction(id));
    }
}