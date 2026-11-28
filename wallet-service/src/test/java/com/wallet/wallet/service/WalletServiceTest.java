
package com.wallet.wallet.service;

import com.wallet.wallet.dto.CreateWalletRequest;
import com.wallet.wallet.dto.DepositRequest;
import com.wallet.wallet.dto.DebitRequest;
import com.wallet.wallet.dto.WalletResponse;
import com.wallet.wallet.entity.Wallet;
import com.wallet.wallet.repository.WalletRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @InjectMocks
    private WalletService walletService;


    // TEST 1: Successfully create wallet
    @Test
    void createWalletSuccessfully() {

        CreateWalletRequest request = new CreateWalletRequest();
        request.setUserId(1L);
        request.setCurrency("inr");

        when(walletRepository.existsByUserId(1L))
                .thenReturn(false);

        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WalletResponse response =
                walletService.createWallet(request);

        assertEquals(1L, response.getUserId());
        assertEquals("INR", response.getCurrency());
        assertEquals(BigDecimal.ZERO, response.getBalance());
        assertEquals("ACTIVE", response.getStatus());

        verify(walletRepository).save(any(Wallet.class));
    }


    // TEST 2: Reject duplicate wallet
    @Test
    void createWalletWhenWalletAlreadyExists() {

        CreateWalletRequest request = new CreateWalletRequest();
        request.setUserId(1L);
        request.setCurrency("INR");

        when(walletRepository.existsByUserId(1L))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.createWallet(request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
    }


    // TEST 3: Reject missing user ID
    @Test
    void createWalletWithoutUserId() {

        CreateWalletRequest request = new CreateWalletRequest();
        request.setCurrency("INR");

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.createWallet(request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
    }


    // TEST 4: Successfully deposit money
    @Test
    void depositSuccessfully() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("500.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        DepositRequest request = new DepositRequest();
        request.setAmount(new BigDecimal("200.00"));

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WalletResponse response =
                walletService.deposit(1L, request);

        assertEquals(
                new BigDecimal("700.00"),
                response.getBalance()
        );
    }


    // TEST 5: Reject zero deposit
    @Test
    void depositWithZeroAmount() {

        DepositRequest request = new DepositRequest();
        request.setAmount(BigDecimal.ZERO);

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.deposit(1L, request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
    }


    // TEST 6: Successfully debit money
    @Test
    void debitSuccessfully() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("1000.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        DebitRequest request = new DebitRequest();
        request.setAmount(new BigDecimal("300.00"));

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WalletResponse response =
                walletService.debit(1L, request);

        assertEquals(
                new BigDecimal("700.00"),
                response.getBalance()
        );
    }


    // TEST 7: Reject insufficient balance
    @Test
    void debitWithInsufficientBalance() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("100.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        DebitRequest request = new DebitRequest();
        request.setAmount(new BigDecimal("500.00"));

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.debit(1L, request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
    }


    // TEST 8: Reject deposit into inactive wallet
    @Test
    void depositIntoInactiveWallet() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("500.00"),
                "INR",
                "BLOCKED",
                LocalDateTime.now()
        );

        DepositRequest request = new DepositRequest();
        request.setAmount(new BigDecimal("100.00"));

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.deposit(1L, request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
    }

    // TEST 9: Deposit into non-existing wallet
    @Test
    void depositIntoNonExistingWallet() {

        DepositRequest request = new DepositRequest();
        request.setAmount(new BigDecimal("100.00"));

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.deposit(1L, request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
    }


    // TEST 10: Debit from non-existing wallet
    @Test
    void debitFromNonExistingWallet() {

        DebitRequest request = new DebitRequest();
        request.setAmount(new BigDecimal("100.00"));

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.debit(1L, request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
    }


    // TEST 11: Reject negative deposit
    @Test
    void depositWithNegativeAmount() {

        DepositRequest request = new DepositRequest();
        request.setAmount(new BigDecimal("-100.00"));

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.deposit(1L, request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
        verify(walletRepository, never()).findByUserId(anyLong());
    }


    // TEST 12: Reject negative debit
    @Test
    void debitWithNegativeAmount() {

        DebitRequest request = new DebitRequest();
        request.setAmount(new BigDecimal("-100.00"));

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.debit(1L, request)
        );

        verify(walletRepository, never()).save(any(Wallet.class));
        verify(walletRepository, never()).findByUserId(anyLong());
    }


    // TEST 13: Retrieve wallet by user ID
    @Test
    void getWalletSuccessfully() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("500.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        WalletResponse response = walletService.getWallet(1L);

        assertEquals(1L, response.getUserId());
        assertEquals(new BigDecimal("500.00"), response.getBalance());
        assertEquals("INR", response.getCurrency());

        verify(walletRepository).findByUserId(1L);
    }


    // TEST 14: Retrieve wallet that does not exist
    @Test
    void getWalletNotFound() {

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.getWallet(1L)
        );
    }


    // TEST 15: Retrieve wallet balance
    @Test
    void getBalanceSuccessfully() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("2500.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        BigDecimal balance = walletService.getBalance(1L);

        assertEquals(new BigDecimal("2500.00"), balance);
    }


    // TEST 16: Retrieve wallet by wallet ID
    @Test
    void getWalletByWalletIdSuccessfully() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("800.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        when(walletRepository.findById(1L))
                .thenReturn(Optional.of(wallet));

        WalletResponse response =
                walletService.getWalletByWalletId(1L);

        assertEquals(new BigDecimal("800.00"), response.getBalance());
        assertEquals("INR", response.getCurrency());

        verify(walletRepository).findById(1L);
    }


    // TEST 17: Debit using wallet ID
    @Test
    void debitByWalletIdSuccessfully() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("1000.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        DebitRequest request = new DebitRequest();
        request.setAmount(new BigDecimal("400.00"));

        when(walletRepository.findById(1L))
                .thenReturn(Optional.of(wallet));

        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WalletResponse response =
                walletService.debitByWalletId(1L, request);

        assertEquals(
                new BigDecimal("600.00"),
                response.getBalance()
        );

        verify(walletRepository).save(any(Wallet.class));
    }


    // TEST 18: Credit using wallet ID
    @Test
    void creditByWalletIdSuccessfully() {

        Wallet wallet = new Wallet(
                1L,
                new BigDecimal("1000.00"),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );

        DepositRequest request = new DepositRequest();
        request.setAmount(new BigDecimal("500.00"));

        when(walletRepository.findById(1L))
                .thenReturn(Optional.of(wallet));

        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WalletResponse response =
                walletService.creditByWalletId(1L, request);

        assertEquals(
                new BigDecimal("1500.00"),
                response.getBalance()
        );

        verify(walletRepository).save(any(Wallet.class));
    }

}
