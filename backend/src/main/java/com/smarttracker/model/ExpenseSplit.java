package com.smarttracker.model;

import java.math.BigDecimal;

public class ExpenseSplit {
    private String userId;
    private long amountCents;
    private BigDecimal percentage;

    public ExpenseSplit() {
    }

    public ExpenseSplit(String userId, long amountCents, BigDecimal percentage) {
        this.userId = userId;
        this.amountCents = amountCents;
        this.percentage = percentage;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public void setAmountCents(long amountCents) {
        this.amountCents = amountCents;
    }

    public BigDecimal getPercentage() {
        return percentage;
    }

    public void setPercentage(BigDecimal percentage) {
        this.percentage = percentage;
    }
}
