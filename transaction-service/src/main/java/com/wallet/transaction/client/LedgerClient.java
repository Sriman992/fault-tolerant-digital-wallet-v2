package com.wallet.transaction.client;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;

@Component
public class LedgerClient {

    private final RestTemplate restTemplate;

    public LedgerClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String createEntry(
            Long transactionId,
            Long walletId,
            String entryType,
            BigDecimal amount,
            BigDecimal balanceAfter) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json");

        String requestBody = """
                {
                    "transactionId": %d,
                    "walletId": %d,
                    "entryType": "%s",
                    "amount": %s,
                    "balanceAfter": %s
                }
                """.formatted(
                    transactionId,
                    walletId,
                    entryType,
                    amount,
                    balanceAfter
                );

        HttpEntity<String> entity =
                new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response =
                restTemplate.exchange(
                        "http://SOAPROJECT-LEDGER-SERVICE/ledger",
                        HttpMethod.POST,
                        entity,
                        String.class
                );

        return response.getBody();
    }
}