
package com.wallet.transaction.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.transaction.dto.SendMoneyRequest;
import com.wallet.transaction.dto.TransactionResponse;
import com.wallet.transaction.service.TransactionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TransactionService transactionService;

    private TransactionResponse createResponse() {

        TransactionResponse response = new TransactionResponse();

        response.setId(101L);
        response.setSenderWalletId(1L);
        response.setReceiverWalletId(2L);
        response.setAmount(new BigDecimal("25.00"));
        response.setStatus("SUCCESS");
        response.setDescription("Test transfer");
        response.setCreatedAt(LocalDateTime.of(2026, 11, 28, 10, 30));

        return response;
    }

    @Test
    void sendMoneySuccessfully() throws Exception {

        TransactionResponse response = createResponse();

        when(transactionService.sendMoney(
                eq(1L),
                any(SendMoneyRequest.class),
                eq("Bearer test-token")
        )).thenReturn(response);

        String request = """
                {
                    "receiverWalletId": 2,
                    "amount": 25.00,
                    "description": "Test transfer"
                }
                """;

        mockMvc.perform(post("/transactions/send")
                .param("senderWalletId", "1")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.senderWalletId").value(1))
                .andExpect(jsonPath("$.receiverWalletId").value(2))
                .andExpect(jsonPath("$.amount").value(25.00))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.description").value("Test transfer"));

        verify(transactionService).sendMoney(
                eq(1L),
                any(SendMoneyRequest.class),
                eq("Bearer test-token")
        );
    }

    @Test
    void getTransactionsSuccessfully() throws Exception {

        TransactionResponse response = createResponse();

        when(transactionService.getTransactions(1L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/transactions")
                .param("walletId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(101))
                .andExpect(jsonPath("$[0].senderWalletId").value(1))
                .andExpect(jsonPath("$[0].receiverWalletId").value(2))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));

        verify(transactionService).getTransactions(1L);
    }

    @Test
    void getTransactionByIdSuccessfully() throws Exception {

        TransactionResponse response = createResponse();

        when(transactionService.getTransaction(101L))
                .thenReturn(response);

        mockMvc.perform(get("/transactions/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.senderWalletId").value(1))
                .andExpect(jsonPath("$.receiverWalletId").value(2))
                .andExpect(jsonPath("$.amount").value(25.00))
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        verify(transactionService).getTransaction(101L);
    }

    @Test
    void rejectSendMoneyRequestWithoutAuthorizationHeader()
            throws Exception {

        String request = """
                {
                    "receiverWalletId": 2,
                    "amount": 25.00,
                    "description": "Test transfer"
                }
                """;

        mockMvc.perform(post("/transactions/send")
                .param("senderWalletId", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
    }

    @Test
    void rejectSendMoneyRequestWithoutSenderWalletId()
            throws Exception {

        String request = """
                {
                    "receiverWalletId": 2,
                    "amount": 25.00,
                    "description": "Test transfer"
                }
                """;

        mockMvc.perform(post("/transactions/send")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
    }
}
