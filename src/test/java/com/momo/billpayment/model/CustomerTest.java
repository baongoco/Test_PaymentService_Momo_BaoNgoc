package com.momo.billpayment.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

public class CustomerTest {
    private Customer customer;

    @BeforeEach
    public void setUp() {
        customer = new Customer();
    }

    @Test
    public void testInitialBalanceIsZero() {
        assertEquals(0, customer.getBalance());
    }

    @Test
    public void testAddFund() {
        customer.addFund(100000);
        assertEquals(100000, customer.getBalance());
    }

    @Test
    public void testAddFundMultipleTimes() {
        customer.addFund(100000);
        customer.addFund(50000);
        assertEquals(150000, customer.getBalance());
    }

    @Test
    public void testAddFundWithNegativeAmount() {
        assertThrows(IllegalArgumentException.class, () -> customer.addFund(-100));
    }

    @Test
    public void testAddFundWithZeroAmount() {
        assertThrows(IllegalArgumentException.class, () -> customer.addFund(0));
    }

    @Test
    public void testDeductBalance() {
        customer.addFund(100000);
        customer.deductBalance(30000);
        assertEquals(70000, customer.getBalance());
    }

    @Test
    public void testDeductBalanceInsufficientFunds() {
        customer.addFund(100000);
        assertThrows(IllegalStateException.class, () -> customer.deductBalance(200000));
    }

    @Test
    public void testDeductBalanceWithNegativeAmount() {
        customer.addFund(100000);
        assertThrows(IllegalArgumentException.class, () -> customer.deductBalance(-50000));
    }
}
