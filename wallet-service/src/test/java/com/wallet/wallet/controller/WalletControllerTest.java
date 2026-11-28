
package com.wallet.wallet.controller;

import com.wallet.wallet.dto.CreateWalletRequest;
import com.wallet.wallet.dto.WalletResponse;
import com.wallet.wallet.exception.GlobalExceptionHandler;
import com.wallet.wallet.service.WalletService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class WalletControllerTest {

    @Mock
    private WalletService walletService;

    @InjectMocks
    private WalletController walletController;

    private MockMvc mockMvc;

    private static final String INTERNAL_SECRET = "test-internal-secret";


    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(
                walletController,
                "internalServiceSecret",
                INTERNAL_SECRET
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(walletController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }


    private Authentication authentication(Long userId) {

        return new UsernamePasswordAuthenticationToken(
                userId,
                null,
                Collections.emptyList()
        );
    }


    private WalletResponse walletResponse(
            Long walletId,
            Long userId,
            String balance) {

        return new WalletResponse(
                walletId,
                userId,
                new BigDecimal(balance),
                "INR",
                "ACTIVE",
                LocalDateTime.now()
        );
    }


    // TEST 1: Create wallet using authenticated user
    @Test
    void createWalletSuccessfully() throws Exception {

        when(walletService.createWallet(any(CreateWalletRequest.class)))
                .thenReturn(walletResponse(1L, 42L, "0.00"));

        mockMvc.perform(
                post("/wallet")
                        .principal(authentication(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "userId": 999,
                                    "currency": "INR"
                                }
                                """)
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value(42))
        .andExpect(jsonPath("$.balance").value(0));

        ArgumentCaptor<CreateWalletRequest> captor =
                ArgumentCaptor.forClass(CreateWalletRequest.class);

        verify(walletService).createWallet(captor.capture());

        // Client-supplied user ID must be ignored.
        org.junit.jupiter.api.Assertions.assertEquals(
                42L,
                captor.getValue().getUserId()
        );
    }


    // TEST 2: Retrieve wallet
    @Test
    void getWalletSuccessfully() throws Exception {

        when(walletService.getWallet(42L))
                .thenReturn(walletResponse(1L, 42L, "500.00"));

        mockMvc.perform(
                get("/wallet")
                        .principal(authentication(42L))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userId").value(42))
        .andExpect(jsonPath("$.balance").value(500));

        verify(walletService).getWallet(42L);
    }


    // TEST 3: Retrieve wallet balance
    @Test
    void getBalanceSuccessfully() throws Exception {

        when(walletService.getBalance(42L))
                .thenReturn(new BigDecimal("1500.00"));

        mockMvc.perform(
                get("/wallet/balance")
                        .principal(authentication(42L))
        )
        .andExpect(status().isOk())
        .andExpect(content().string("1500.00"));

        verify(walletService).getBalance(42L);
    }


    // TEST 4: Deposit money
    @Test
    void depositSuccessfully() throws Exception {

        when(walletService.deposit(
                eq(42L),
                any()
        )).thenReturn(walletResponse(1L, 42L, "700.00"));

        mockMvc.perform(
                post("/wallet/deposit")
                        .principal(authentication(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "amount": 200.00
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.balance").value(700));

        verify(walletService).deposit(eq(42L), any());
    }


    // TEST 5: Debit money
    @Test
    void debitSuccessfully() throws Exception {

        when(walletService.debit(
                eq(42L),
                any()
        )).thenReturn(walletResponse(1L, 42L, "300.00"));

        mockMvc.perform(
                post("/wallet/debit")
                        .param("userId", "42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "amount": 200.00
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.balance").value(300));

        verify(walletService).debit(eq(42L), any());
    }


    // TEST 6: Internal service retrieves wallet by wallet ID
    @Test
    void getWalletByWalletIdSuccessfully() throws Exception {

        when(walletService.getWalletByWalletId(1L))
                .thenReturn(walletResponse(1L, 42L, "1000.00"));

        mockMvc.perform(
                get("/wallet/1")
                        .header("X-Internal-Service", INTERNAL_SECRET)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.balance").value(1000));

        verify(walletService).getWalletByWalletId(1L);
    }


    // TEST 7: Reject unauthorized internal request
    @Test
    void rejectUnauthorizedInternalRequest() throws Exception {

        mockMvc.perform(
                get("/wallet/1")
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message")
                .value("Unauthorized internal service request"));

        verifyNoInteractions(walletService);
    }


    // TEST 8: Internal service debits wallet
    @Test
    void debitByWalletIdSuccessfully() throws Exception {

        when(walletService.debitByWalletId(
                eq(1L),
                any()
        )).thenReturn(walletResponse(1L, 42L, "700.00"));

        mockMvc.perform(
                post("/wallet/1/debit")
                        .header("X-Internal-Service", INTERNAL_SECRET)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "amount": 300.00
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.balance").value(700));

        verify(walletService).debitByWalletId(eq(1L), any());
    }


    // TEST 9: Internal service credits wallet
    @Test
    void creditByWalletIdSuccessfully() throws Exception {

        when(walletService.creditByWalletId(
                eq(1L),
                any()
        )).thenReturn(walletResponse(1L, 42L, "1500.00"));

        mockMvc.perform(
                post("/wallet/1/credit")
                        .header("X-Internal-Service", INTERNAL_SECRET)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "amount": 500.00
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.balance").value(1500));

        verify(walletService).creditByWalletId(eq(1L), any());
    }

}
