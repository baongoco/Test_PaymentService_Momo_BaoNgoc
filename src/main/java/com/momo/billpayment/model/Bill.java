package com.momo.billpayment.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

public class Bill implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private String type;
    private long amount;
    private LocalDate dueDate;
    private BillState state;
    private String provider;

    public Bill(int id, String type, long amount, LocalDate dueDate, BillState state, String provider) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.dueDate = dueDate;
        this.state = state;
        this.provider = provider;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public BillState getState() {
        return state;
    }

    public void setState(BillState state) {
        this.state = state;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Bill bill = (Bill) o;
        return id == bill.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Bill{" +
                "id=" + id +
                ", type='" + type + '\'' +
                ", amount=" + amount +
                ", dueDate=" + dueDate +
                ", state=" + state +
                ", provider='" + provider + '\'' +
                '}';
    }
}
