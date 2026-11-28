
package com.wallet.wallet.repository;

import com.wallet.wallet.entity.Wallet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class WalletRepositoryIntegrationTest {

    @Autowired
    private WalletRepository walletRepository;


    // TEST 1: Save and retrieve wallet
    @Test
    void saveAndRetrieveWallet() {

        Wallet wallet = new Wallet(
                101L,
                new BigDecimal("1000.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        Wallet savedWallet = walletRepository.saveAndFlush(wallet);

        assertNotNull(savedWallet.getId());

        Optional<Wallet> result =
                walletRepository.findById(savedWallet.getId());

        assertTrue(result.isPresent());

        assertEquals(
                new BigDecimal("1000.00"),
                result.get().getBalance()
        );
    }


    // TEST 2: Find wallet using user ID
    @Test
    void findWalletByUserId() {

        Wallet wallet = new Wallet(
                102L,
                new BigDecimal("500.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        walletRepository.saveAndFlush(wallet);

        Optional<Wallet> result =
                walletRepository.findByUserId(102L);

        assertTrue(result.isPresent());

        assertEquals(102L, result.get().getUserId());
    }


    // TEST 3: Check whether wallet exists
    @Test
    void checkWalletExistsByUserId() {

        Wallet wallet = new Wallet(
                103L,
                new BigDecimal("200.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        walletRepository.saveAndFlush(wallet);

        assertTrue(walletRepository.existsByUserId(103L));

        assertFalse(walletRepository.existsByUserId(999L));
    }


    // TEST 4: Prevent duplicate wallets for same user
    @Test
    void preventDuplicateWalletForSameUser() {

        Wallet firstWallet = new Wallet(
                104L,
                new BigDecimal("100.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        Wallet secondWallet = new Wallet(
                104L,
                new BigDecimal("200.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        walletRepository.saveAndFlush(firstWallet);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> walletRepository.saveAndFlush(secondWallet)
        );
    }

}
