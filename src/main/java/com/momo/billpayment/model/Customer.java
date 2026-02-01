package com.momo.billpayment.model;

import java.io.Serializable;

public class Customer implements Serializable {
    private static final long serialVersionUID = 1L;

    private long balance;

    public Customer() {
        this.balance = 0;
    }

    public Customer(long balance) {
        this.balance = balance;
    }

    public long getBalance() {
        return balance;
    }

    public void addFund(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        this.balance += amount;
    }

    public void deductBalance(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (this.balance < amount) {
            throw new IllegalStateException("Insufficient balance");
        }
        this.balance -= amount;
    }

    @Override
    public String toString() {
        return "Customer{" +
                "balance=" + balance +
                '}';
    }
}
