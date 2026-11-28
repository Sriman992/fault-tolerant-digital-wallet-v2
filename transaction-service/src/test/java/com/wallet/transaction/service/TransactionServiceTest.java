
package com.wallet.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.transaction.client.LedgerClient;
import com.wallet.transaction.client.WalletClient;
import com.wallet.transaction.dto.SendMoneyRequest;
import com.wallet.transaction.dto.TransactionResponse;
import com.wallet.transaction.entity.Transaction;
import com.wallet.transaction.repository.TransactionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private WalletClient walletClient;

    @Mock
    private LedgerClient ledgerClient;

    private TransactionService transactionService;

    private final String authorization = "Bearer test-token";

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(
                transactionRepository,
                walletClient,
                ledgerClient,
                new ObjectMapper()
        );
    }

    private SendMoneyRequest createRequest(
            Long receiverId,
            String amount) {

        SendMoneyRequest request = new SendMoneyRequest();
        request.setReceiverWalletId(receiverId);
        request.setAmount(new BigDecimal(amount));
        request.setDescription("Test transfer");

        return request;
    }

    private String walletJson(
            Long id,
            String balance,
            String status) {

        return """
                {
                    "id": %d,
                    "balance": %s,
                    "status": "%s"
                }
                """.formatted(id, balance, status);
    }

    @Test
    void sendMoneySuccessfully() {

        SendMoneyRequest request = createRequest(2L, "10.00");

        when(walletClient.getWallet(1L, authorization))
                .thenReturn(walletJson(1L, "100.00", "ACTIVE"));

        when(walletClient.getWallet(2L, authorization))
                .thenReturn(walletJson(2L, "50.00", "ACTIVE"));

        when(walletClient.debit(
                eq(1L), eq(authorization), anyString()))
                .thenReturn(walletJson(1L, "90.00", "ACTIVE"));

        when(walletClient.deposit(
                eq(2L), eq(authorization), anyString()))
                .thenReturn(walletJson(2L, "60.00", "ACTIVE"));

        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> {
                    Transaction transaction = invocation.getArgument(0);
                    ReflectionTestUtils.setField(transaction, "id", 101L);
                    return transaction;
                });

        TransactionResponse response =
                transactionService.sendMoney(1L, request, authorization);

        assertNotNull(response);
        assertEquals(101L, response.getId());
        assertEquals(1L, response.getSenderWalletId());
        assertEquals(2L, response.getReceiverWalletId());
        assertEquals(0, new BigDecimal("10.00")
                .compareTo(response.getAmount()));
        assertEquals("SUCCESS", response.getStatus());

        verify(walletClient).debit(
                eq(1L), eq(authorization), anyString());

        verify(walletClient).deposit(
                eq(2L), eq(authorization), anyString());

    }

    @Test
    void rejectMissingReceiverWalletId() {

        SendMoneyRequest request = createRequest(null, "10.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verifyNoInteractions(walletClient);
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void rejectNullAmount() {

        SendMoneyRequest request = createRequest(2L, "10.00");
        request.setAmount(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verifyNoInteractions(walletClient);
    }

    @Test
    void rejectZeroAmount() {

        SendMoneyRequest request = createRequest(2L, "0.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verifyNoInteractions(walletClient);
    }

    @Test
    void rejectNegativeAmount() {

        SendMoneyRequest request = createRequest(2L, "-10.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verifyNoInteractions(walletClient);
    }

    @Test
    void rejectTransferToSameWallet() {

        SendMoneyRequest request = createRequest(1L, "10.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verifyNoInteractions(walletClient);
    }

    @Test
    void rejectInactiveSenderWallet() {

        SendMoneyRequest request = createRequest(2L, "10.00");

        when(walletClient.getWallet(1L, authorization))
                .thenReturn(walletJson(1L, "100.00", "INACTIVE"));

        assertThrows(
                IllegalStateException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verify(walletClient, never())
                .debit(anyLong(), anyString(), anyString());

        verifyNoInteractions(transactionRepository);
    }

    @Test
    void rejectInsufficientBalance() {

        SendMoneyRequest request = createRequest(2L, "150.00");

        when(walletClient.getWallet(1L, authorization))
                .thenReturn(walletJson(1L, "100.00", "ACTIVE"));

        when(walletClient.getWallet(2L, authorization))
                .thenReturn(walletJson(2L, "50.00", "ACTIVE"));

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verify(walletClient, never())
                .debit(anyLong(), anyString(), anyString());

        verifyNoInteractions(transactionRepository);
    }

    @Test
    void compensateSenderWhenReceiverCreditFails() {

        SendMoneyRequest request = createRequest(2L, "10.00");

        when(walletClient.getWallet(1L, authorization))
                .thenReturn(walletJson(1L, "100.00", "ACTIVE"));

        when(walletClient.getWallet(2L, authorization))
                .thenReturn(walletJson(2L, "50.00", "ACTIVE"));

        when(walletClient.debit(
                eq(1L), eq(authorization), anyString()))
                .thenReturn(walletJson(1L, "90.00", "ACTIVE"));

        when(walletClient.deposit(
                eq(2L), eq(authorization), anyString()))
                .thenThrow(new RuntimeException("Receiver service unavailable"));

        assertThrows(
                IllegalStateException.class,
                () -> transactionService.sendMoney(
                        1L, request, authorization)
        );

        verify(walletClient).deposit(
                eq(1L), eq(authorization), anyString());

        verify(transactionRepository, never())
                .save(any(Transaction.class));

        verifyNoInteractions(ledgerClient);
    }

    @Test
    void getTransactionsForWalletSuccessfully() {

        Transaction transaction = new Transaction();
        transaction.setSenderWalletId(1L);
        transaction.setReceiverWalletId(2L);
        transaction.setAmount(new BigDecimal("25.00"));
        transaction.setStatus("SUCCESS");
        transaction.setDescription("Test transfer");

        when(transactionRepository
                .findBySenderWalletIdOrReceiverWalletId(1L, 1L))
                .thenReturn(List.of(transaction));

        List<TransactionResponse> result =
                transactionService.getTransactions(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getSenderWalletId());
        assertEquals(2L, result.get(0).getReceiverWalletId());
        assertEquals("SUCCESS", result.get(0).getStatus());

        verify(transactionRepository)
                .findBySenderWalletIdOrReceiverWalletId(1L, 1L);
    }

    @Test
    void getTransactionSuccessfully() {

        Transaction transaction = new Transaction();
        transaction.setSenderWalletId(1L);
        transaction.setReceiverWalletId(2L);
        transaction.setAmount(new BigDecimal("25.00"));
        transaction.setStatus("SUCCESS");

        when(transactionRepository.findById(101L))
                .thenReturn(Optional.of(transaction));

        TransactionResponse response =
                transactionService.getTransaction(101L);

        assertNotNull(response);
        assertEquals(1L, response.getSenderWalletId());
        assertEquals(2L, response.getReceiverWalletId());
        assertEquals("SUCCESS", response.getStatus());
    }

    @Test
    void throwExceptionWhenTransactionNotFound() {

        when(transactionRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getTransaction(999L)
        );
    }
}
