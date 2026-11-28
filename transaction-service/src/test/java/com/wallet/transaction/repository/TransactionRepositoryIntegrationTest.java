
package com.wallet.transaction.repository;

import com.wallet.transaction.entity.Transaction;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class TransactionRepositoryIntegrationTest {

    @Autowired
    private TransactionRepository transactionRepository;

    private Transaction createTransaction(
            Long senderId,
            Long receiverId,
            String amount) {

        Transaction transaction = new Transaction();

        transaction.setSenderWalletId(senderId);
        transaction.setReceiverWalletId(receiverId);
        transaction.setAmount(new BigDecimal(amount));
        transaction.setStatus("SUCCESS");
        transaction.setDescription("Test transfer");
        transaction.setCreatedAt(LocalDateTime.now());

        return transaction;
    }

    @Test
    void saveAndRetrieveTransactionSuccessfully() {

        Transaction transaction =
                createTransaction(1L, 2L, "100.00");

        Transaction saved =
                transactionRepository.saveAndFlush(transaction);

        assertNotNull(saved.getId());

        Optional<Transaction> result =
                transactionRepository.findById(saved.getId());

        assertTrue(result.isPresent());

        Transaction retrieved = result.get();

        assertEquals(1L, retrieved.getSenderWalletId());
        assertEquals(2L, retrieved.getReceiverWalletId());

        assertEquals(
                0,
                new BigDecimal("100.00")
                        .compareTo(retrieved.getAmount())
        );

        assertEquals("SUCCESS", retrieved.getStatus());
        assertEquals("Test transfer", retrieved.getDescription());
        assertNotNull(retrieved.getCreatedAt());
    }

    @Test
    void findTransactionsBySenderWalletId() {

        transactionRepository.saveAndFlush(
                createTransaction(1L, 2L, "100.00"));

        transactionRepository.saveAndFlush(
                createTransaction(1L, 3L, "200.00"));

        transactionRepository.saveAndFlush(
                createTransaction(4L, 5L, "300.00"));

        List<Transaction> result =
                transactionRepository
                        .findBySenderWalletIdOrReceiverWalletId(1L, 1L);

        assertEquals(2, result.size());

        assertTrue(result.stream().allMatch(
                t -> t.getSenderWalletId().equals(1L)
        ));
    }

    @Test
    void findTransactionsByReceiverWalletId() {

        transactionRepository.saveAndFlush(
                createTransaction(1L, 2L, "100.00"));

        transactionRepository.saveAndFlush(
                createTransaction(3L, 2L, "200.00"));

        transactionRepository.saveAndFlush(
                createTransaction(4L, 5L, "300.00"));

        List<Transaction> result =
                transactionRepository
                        .findBySenderWalletIdOrReceiverWalletId(2L, 2L);

        assertEquals(2, result.size());

        assertTrue(result.stream().allMatch(
                t -> t.getReceiverWalletId().equals(2L)
        ));
    }

    @Test
    void findTransactionsForSenderAndReceiverWallet() {

        transactionRepository.saveAndFlush(
                createTransaction(1L, 2L, "100.00"));

        transactionRepository.saveAndFlush(
                createTransaction(3L, 1L, "200.00"));

        transactionRepository.saveAndFlush(
                createTransaction(4L, 5L, "300.00"));

        List<Transaction> result =
                transactionRepository
                        .findBySenderWalletIdOrReceiverWalletId(1L, 1L);

        assertEquals(2, result.size());

        assertTrue(result.stream().anyMatch(
                t -> t.getSenderWalletId().equals(1L)
        ));

        assertTrue(result.stream().anyMatch(
                t -> t.getReceiverWalletId().equals(1L)
        ));
    }

    @Test
    void returnEmptyListWhenWalletHasNoTransactions() {

        transactionRepository.saveAndFlush(
                createTransaction(1L, 2L, "100.00"));

        List<Transaction> result =
                transactionRepository
                        .findBySenderWalletIdOrReceiverWalletId(99L, 99L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}
