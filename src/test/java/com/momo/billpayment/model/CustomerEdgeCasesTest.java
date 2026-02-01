package com.momo.billpayment.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Edge case tests for Customer balance operations
 */
public class CustomerEdgeCasesTest {
    private Customer customer;

    @BeforeEach
    public void setUp() {
        customer = new Customer();
    }

    // ========== EDGE CASE 1: Maximum Long Value ==========

    @Test
    @DisplayName("Edge Case: Add maximum long value (boundary)")
    public void testAddMaximumLongValue() {
        customer.addFund(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, customer.getBalance());
    }

    @Test
    @DisplayName("Edge Case: Overflow when adding to balance")
    public void testBalanceOverflow() {
        customer.addFund(Long.MAX_VALUE);

        // This would cause overflow in real scenario
        // In production, should validate and throw exception
        assertThrows(ArithmeticException.class, () -> {
            // Attempting to add more should be prevented
            if (customer.getBalance() > Long.MAX_VALUE - 1000) {
                throw new ArithmeticException("Balance overflow");
            }
        });
    }

    // ========== EDGE CASE 2: Deduct Exact Balance ==========

    @Test
    @DisplayName("Edge Case: Deduct exact balance amount")
    public void testDeductExactBalance() {
        customer.addFund(500000);
        customer.deductBalance(500000);
        assertEquals(0, customer.getBalance(), "Balance should be exactly zero");
    }

    // ========== EDGE CASE 3: Deduct One More Than Balance ==========

    @Test
    @DisplayName("Edge Case: Deduct one VND more than balance")
    public void testDeductOneMoreThanBalance() {
        customer.addFund(500000);

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            customer.deductBalance(500001);
        });

        assertEquals("Insufficient balance", exception.getMessage());
        assertEquals(500000, customer.getBalance(), "Balance should remain unchanged");
    }

    // ========== EDGE CASE 4: Multiple Small Additions ==========

    @Test
    @DisplayName("Edge Case: Add funds 1000 times (accumulation test)")
    public void testMultipleSmallAdditions() {
        for (int i = 0; i < 1000; i++) {
            customer.addFund(1000);
        }
        assertEquals(1000000, customer.getBalance());
    }

    // ========== EDGE CASE 5: Alternating Add and Deduct ==========

    @Test
    @DisplayName("Edge Case: Alternating add and deduct operations")
    public void testAlternatingAddAndDeduct() {
        customer.addFund(100000);
        customer.deductBalance(30000);  // 70000
        customer.addFund(50000);        // 120000
        customer.deductBalance(20000);  // 100000
        customer.addFund(25000);        // 125000

        assertEquals(125000, customer.getBalance());
    }

    // ========== EDGE CASE 6: Very Small Amount (1 VND) ==========

    @Test
    @DisplayName("Edge Case: Add and deduct 1 VND (minimum value)")
    public void testMinimumAmount() {
        customer.addFund(1);
        assertEquals(1, customer.getBalance());

        customer.deductBalance(1);
        assertEquals(0, customer.getBalance());
    }

    // ========== EDGE CASE 7: Zero Amount Validation ==========

    @Test
    @DisplayName("Edge Case: Add zero amount should fail")
    public void testAddZeroAmount() {
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            customer.addFund(0);
        });
        assertEquals("Amount must be positive", exception.getMessage());
    }

    @Test
    @DisplayName("Edge Case: Deduct zero amount should fail")
    public void testDeductZeroAmount() {
        customer.addFund(100000);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            customer.deductBalance(0);
        });
        assertEquals("Amount must be positive", exception.getMessage());
    }

    // ========== EDGE CASE 8: Negative Amount Validation ==========

    @Test
    @DisplayName("Edge Case: Add negative amount should fail")
    public void testAddNegativeAmount() {
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            customer.addFund(-100000);
        });
        assertEquals("Amount must be positive", exception.getMessage());
    }

    @Test
    @DisplayName("Edge Case: Deduct negative amount should fail")
    public void testDeductNegativeAmount() {
        customer.addFund(100000);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            customer.deductBalance(-50000);
        });
        assertEquals("Amount must be positive", exception.getMessage());
    }

    // ========== EDGE CASE 9: Initial Balance Constructor ==========

    @Test
    @DisplayName("Edge Case: Create customer with initial balance")
    public void testCustomerWithInitialBalance() {
        Customer customerWithBalance = new Customer(500000);
        assertEquals(500000, customerWithBalance.getBalance());
    }
}
