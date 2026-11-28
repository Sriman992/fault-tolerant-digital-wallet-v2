package com.wallet.transaction.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class WalletClient {

    private final RestTemplate restTemplate;

    @Value("${wallet.internal.service-secret}")
    private String internalServiceSecret;

    public WalletClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String getWallet(
            Long walletId,
            String authorizationHeader) {

        HttpHeaders headers = new HttpHeaders();

        headers.set("Authorization", authorizationHeader);
        headers.set("X-Internal-Service", internalServiceSecret);

        HttpEntity<Void> entity =
                new HttpEntity<>(headers);

        ResponseEntity<String> response =
                restTemplate.exchange(
                        "http://SOAPROJECT-WALLET-SERVICE/wallet/"
                                + walletId,
                        HttpMethod.GET,
                        entity,
                        String.class
                );

        return response.getBody();
    }

    public String debit(
            Long walletId,
            String authorizationHeader,
            String requestBody) {

        HttpHeaders headers = new HttpHeaders();

        headers.set("Authorization", authorizationHeader);
        headers.set("X-Internal-Service", internalServiceSecret);
        headers.set("Content-Type", "application/json");

        HttpEntity<String> entity =
                new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response =
                restTemplate.exchange(
                        "http://SOAPROJECT-WALLET-SERVICE/wallet/"
                                + walletId
                                + "/debit",
                        HttpMethod.POST,
                        entity,
                        String.class
                );

        return response.getBody();
    }

    public String deposit(
            Long walletId,
            String authorizationHeader,
            String requestBody) {

        HttpHeaders headers = new HttpHeaders();

        headers.set("Authorization", authorizationHeader);
        headers.set("X-Internal-Service", internalServiceSecret);
        headers.set("Content-Type", "application/json");

        HttpEntity<String> entity =
                new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response =
                restTemplate.exchange(
                        "http://SOAPROJECT-WALLET-SERVICE/wallet/"
                                + walletId
                                + "/credit",
                        HttpMethod.POST,
                        entity,
                        String.class
                );

        return response.getBody();
    }
}