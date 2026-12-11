package com.smarttracker.algorithm;

/**
 * Node stored in PriorityQueues during greedy debt simplification.
 */
public record BalanceNode(String userId, long amountCents) {
}
