package com.smarttracker.model;

public record DebtTransfer(String fromUserId, String toUserId, long amountCents) {
}
