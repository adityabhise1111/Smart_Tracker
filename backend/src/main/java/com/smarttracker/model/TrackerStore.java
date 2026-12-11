package com.smarttracker.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrackerStore {
    private Map<String, User> users = new HashMap<>();
    private Map<String, Group> groups = new HashMap<>();
    private List<Expense> expenses = new ArrayList<>();
    private List<Settlement> settlements = new ArrayList<>();

    public TrackerStore() {
    }

    public Map<String, User> getUsers() {
        return users;
    }

    public void setUsers(Map<String, User> users) {
        this.users = users != null ? users : new HashMap<>();
    }

    public Map<String, Group> getGroups() {
        return groups;
    }

    public void setGroups(Map<String, Group> groups) {
        this.groups = groups != null ? groups : new HashMap<>();
    }

    public List<Expense> getExpenses() {
        return expenses;
    }

    public void setExpenses(List<Expense> expenses) {
        this.expenses = expenses != null ? expenses : new ArrayList<>();
    }

    public List<Settlement> getSettlements() {
        return settlements;
    }

    public void setSettlements(List<Settlement> settlements) {
        this.settlements = settlements != null ? settlements : new ArrayList<>();
    }
}
