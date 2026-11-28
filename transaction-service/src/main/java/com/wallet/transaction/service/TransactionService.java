package com.wallet.transaction.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.transaction.client.LedgerClient;
import com.wallet.transaction.client.WalletClient;
import com.wallet.transaction.dto.SendMoneyRequest;
import com.wallet.transaction.dto.TransactionResponse;
import com.wallet.transaction.entity.Transaction;
import com.wallet.transaction.repository.TransactionRepository;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletClient walletClient;
    private final LedgerClient ledgerClient;
    private final ObjectMapper objectMapper;

    public TransactionService(
            TransactionRepository transactionRepository,
            WalletClient walletClient,
            LedgerClient ledgerClient,
            ObjectMapper objectMapper) {

        this.transactionRepository = transactionRepository;
        this.walletClient = walletClient;
        this.ledgerClient = ledgerClient;
        this.objectMapper = objectMapper;
    }

    public TransactionResponse sendMoney(
            Long senderWalletId,
            SendMoneyRequest request,
            String authorizationHeader) {

        // Validate request

        if (request.getReceiverWalletId() == null) {
            throw new IllegalArgumentException(
                    "Receiver wallet ID is required");
        }

        if (request.getAmount() == null ||
                request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Amount must be greater than zero");
        }

        if (senderWalletId.equals(request.getReceiverWalletId())) {
            throw new IllegalArgumentException(
                    "Sender and receiver wallets must be different");
        }

        // Validate sender wallet

        String senderWalletJson = walletClient.getWallet(
                senderWalletId,
                authorizationHeader);

        JsonNode senderWallet = parseJson(senderWalletJson);

        // Validate receiver wallet

        String receiverWalletJson = walletClient.getWallet(
                request.getReceiverWalletId(),
                authorizationHeader);

        JsonNode receiverWallet = parseJson(receiverWalletJson);

        validateWallet(senderWallet, "Sender");
        validateWallet(receiverWallet, "Receiver");

        // Check sender balance

        BigDecimal senderBalance =
                senderWallet.get("balance").decimalValue();

        if (senderBalance.compareTo(request.getAmount()) < 0) {
            throw new IllegalArgumentException("Insufficient balance");
        }

        // Debit sender

        String debitRequest = """
                {
                    "amount": %s
                }
                """.formatted(request.getAmount());

        String updatedSenderWalletJson = walletClient.debit(
                senderWalletId,
                authorizationHeader,
                debitRequest);

        JsonNode updatedSenderWallet =
                parseJson(updatedSenderWalletJson);

        BigDecimal senderBalanceAfter =
                updatedSenderWallet.get("balance").decimalValue();

        // Credit receiver

        String depositRequest = """
                {
                    "amount": %s
                }
                """.formatted(request.getAmount());

        String updatedReceiverWalletJson;

        try {

            updatedReceiverWalletJson = walletClient.deposit(
                    request.getReceiverWalletId(),
                    authorizationHeader,
                    depositRequest);

        } catch (Exception exception) {

            // Compensating action:
            // return the money to the sender if receiver credit fails.

            walletClient.deposit(
                    senderWalletId,
                    authorizationHeader,
                    depositRequest);

            throw new IllegalStateException(
                    "Receiver credit failed. Sender debit was compensated.",
                    exception);
        }

        JsonNode updatedReceiverWallet =
                parseJson(updatedReceiverWalletJson);

        BigDecimal receiverBalanceAfter =
                updatedReceiverWallet.get("balance").decimalValue();

        // Create successful transaction record

        Transaction transaction = new Transaction();

        transaction.setSenderWalletId(senderWalletId);
        transaction.setReceiverWalletId(request.getReceiverWalletId());
        transaction.setAmount(request.getAmount());
        transaction.setStatus("SUCCESS");
        transaction.setDescription(request.getDescription());
        transaction.setCreatedAt(LocalDateTime.now());

        Transaction savedTransaction =
                transactionRepository.save(transaction);

        // ============================================================
        // CREATE LEDGER ENTRIES
        // ============================================================

        // Sender DEBIT entry

        ledgerClient.createEntry(
                savedTransaction.getId(),
                senderWalletId,
                "DEBIT",
                request.getAmount(),
                senderBalanceAfter
        );

        // Receiver CREDIT entry

        ledgerClient.createEntry(
                savedTransaction.getId(),
                request.getReceiverWalletId(),
                "CREDIT",
                request.getAmount(),
                receiverBalanceAfter
        );

        return toResponse(savedTransaction);
    }

    public List<TransactionResponse> getTransactions(Long walletId) {

        return transactionRepository
                .findBySenderWalletIdOrReceiverWalletId(walletId, walletId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public TransactionResponse getTransaction(Long id) {

        Transaction transaction =
                transactionRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Transaction not found"));

        return toResponse(transaction);
    }

    private JsonNode parseJson(String json) {

        try {

            return objectMapper.readTree(json);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Invalid response received from Wallet Service",
                    exception);
        }
    }

    private void validateWallet(
            JsonNode wallet,
            String walletType) {

        if (wallet.get("id") == null) {

            throw new IllegalStateException(
                    walletType + " wallet not found");
        }

        String status =
                wallet.get("status").asText();

        if (!"ACTIVE".equalsIgnoreCase(status)) {

            throw new IllegalStateException(
                    walletType + " wallet is inactive");
        }
    }

    private TransactionResponse toResponse(
            Transaction transaction) {

        TransactionResponse response =
                new TransactionResponse();

        response.setId(transaction.getId());
        response.setSenderWalletId(
                transaction.getSenderWalletId());
        response.setReceiverWalletId(
                transaction.getReceiverWalletId());
        response.setAmount(transaction.getAmount());
        response.setStatus(transaction.getStatus());
        response.setDescription(transaction.getDescription());
        response.setCreatedAt(transaction.getCreatedAt());

        return response;
    }
}