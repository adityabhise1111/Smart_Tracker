package com.smarttracker.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Expense {
    private String id;
    private String groupId;
    private String description;
    private long amountCents;
    private String currency = "USD";
    private Category category;
    private String paidByUserId;
    private SplitType splitType;
    private List<ExpenseSplit> splits = new ArrayList<>();
    private LocalDate expenseDate;
    private Instant createdAt;

    public Expense() {
    }

    public Expense(
            String id,
            String groupId,
            String description,
            long amountCents,
            String currency,
            Category category,
            String paidByUserId,
            SplitType splitType,
            List<ExpenseSplit> splits,
            LocalDate expenseDate,
            Instant createdAt) {
        this.id = id;
        this.groupId = groupId;
        this.description = description;
        this.amountCents = amountCents;
        this.currency = currency != null ? currency : "USD";
        this.category = category != null ? category : Category.OTHER;
        this.paidByUserId = paidByUserId;
        this.splitType = splitType;
        this.splits = splits != null ? new ArrayList<>(splits) : new ArrayList<>();
        this.expenseDate = expenseDate != null ? expenseDate : LocalDate.now();
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public void setAmountCents(long amountCents) {
        this.amountCents = amountCents;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getPaidByUserId() {
        return paidByUserId;
    }

    public void setPaidByUserId(String paidByUserId) {
        this.paidByUserId = paidByUserId;
    }

    public SplitType getSplitType() {
        return splitType;
    }

    public void setSplitType(SplitType splitType) {
        this.splitType = splitType;
    }

    public List<ExpenseSplit> getSplits() {
        return splits;
    }

    public void setSplits(List<ExpenseSplit> splits) {
        this.splits = splits != null ? new ArrayList<>(splits) : new ArrayList<>();
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Expense expense)) return false;
        return Objects.equals(id, expense.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
