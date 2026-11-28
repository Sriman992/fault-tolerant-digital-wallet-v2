package com.wallet.wallet.dto;

import java.math.BigDecimal;

public class DebitRequest {

    private BigDecimal amount;

    public DebitRequest() {
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}