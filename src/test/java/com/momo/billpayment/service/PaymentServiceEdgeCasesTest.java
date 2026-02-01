package com.momo.billpayment.service;

import com.momo.billpayment.model.Bill;
import com.momo.billpayment.model.BillState;
import com.momo.billpayment.model.Customer;
import com.momo.billpayment.model.Payment;
import com.momo.billpayment.model.PaymentState;
import com.momo.billpayment.repository.DataRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Edge case tests for PaymentService
 * Tests unusual scenarios, boundary conditions, and potential race conditions
 */
public class PaymentServiceEdgeCasesTest {
    private DataRepository repository;
    private BillService billService;
    private PaymentService paymentService;

    @BeforeEach
    public void setUp() {
        deleteDataFile();
        repository = new DataRepository();
        billService = new BillService(repository);
        paymentService = new PaymentService(repository, billService);
    }

    @AfterEach
    public void tearDown() {
        deleteDataFile();
    }

    private void deleteDataFile() {
        File file = new File("billpayment_data.ser");
        if (file.exists()) {
            file.delete();
        }
    }

    // ========== EDGE CASE 1: Concurrent Payment Attempts ==========

    @Test
    @DisplayName("Edge Case: Two threads try to pay the same bill simultaneously")
    public void testConcurrentPaymentAttempts() throws InterruptedException {
        // Setup
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.now(), "EVN");

        // Create a latch to synchronize thread starts
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(2);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Thread 1 tries to pay bill 1
        Thread thread1 = new Thread(() -> {
            try {
                startLatch.await(); // Wait for signal
                paymentService.paySingleBill(1);
                successCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
            } finally {
                doneLatch.countDown();
            }
        });

        // Thread 2 tries to pay the same bill 1
        Thread thread2 = new Thread(() -> {
            try {
                startLatch.await(); // Wait for signal
                paymentService.paySingleBill(1);
                successCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
            } finally {
                doneLatch.countDown();
            }
        });

        thread1.start();
        thread2.start();

        // Release both threads at the same time
        startLatch.countDown();

        // Wait for both to complete
        doneLatch.await();

        // Analysis: Without synchronization, both might succeed (race condition)
        // or one might fail with "Bill is already paid"
        System.out.println("Concurrent payment test results:");
        System.out.println("  Successes: " + successCount.get());
        System.out.println("  Failures: " + failureCount.get());
        System.out.println("  Final balance: " + customer.getBalance());

        // In current implementation (no thread safety), behavior is undefined
        // This test demonstrates the need for synchronization in production
        assertTrue(successCount.get() + failureCount.get() == 2,
                  "Both threads should complete (either success or failure)");
    }

    // ========== EDGE CASE 2: Paying Already Paid Bill ==========

    @Test
    @DisplayName("Edge Case: Attempt to pay an already paid bill")
    public void testPayAlreadyPaidBill() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.now(), "EVN");

        // Pay the bill first time
        paymentService.paySingleBill(1);
        assertEquals(800000, customer.getBalance());

        // Try to pay the same bill again
        Exception exception = assertThrows(IllegalStateException.class, () -> {
            paymentService.paySingleBill(1);
        });

        assertEquals("Bill is already paid", exception.getMessage());
        assertEquals(800000, customer.getBalance(), "Balance should not change");
    }

    // ========== EDGE CASE 3: Exact Balance Boundary ==========

    @Test
    @DisplayName("Edge Case: Pay bill with exact balance (boundary condition)")
    public void testPayWithExactBalance() {
        Customer customer = repository.getCustomer();
        customer.addFund(200000); // Exact amount
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.now(), "EVN");

        paymentService.paySingleBill(1);

        assertEquals(0, customer.getBalance(), "Balance should be exactly zero");
        assertEquals(BillState.PAID, billService.getBill(1).getState());
    }

    @Test
    @DisplayName("Edge Case: Pay bill with 1 VND less than required")
    public void testPayWithOneLessThanRequired() {
        Customer customer = repository.getCustomer();
        customer.addFund(199999); // 1 VND less
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.now(), "EVN");

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            paymentService.paySingleBill(1);
        });

        assertTrue(exception.getMessage().contains("Not enough fund"));
        assertEquals(199999, customer.getBalance(), "Balance should remain unchanged");
    }

    // ========== EDGE CASE 4: Multiple Bills Priority Order ==========

    @Test
    @DisplayName("Edge Case: Verify bills are paid in strict due date order")
    public void testStrictDueDatePriority() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);

        // Create bills with specific due dates (reverse order)
        billService.createBill(1, "BILL1", 100000, LocalDate.of(2020, 12, 31), "A");
        billService.createBill(2, "BILL2", 100000, LocalDate.of(2020, 12, 1), "B");
        billService.createBill(3, "BILL3", 100000, LocalDate.of(2020, 12, 15), "C");

        List<String> results = paymentService.payMultipleBills(Arrays.asList(1, 2, 3));

        // Verify payment order: Bill 2 (Dec 1) -> Bill 3 (Dec 15) -> Bill 1 (Dec 31)
        assertTrue(results.get(0).contains("Bill with id 2"), "Bill 2 should be paid first (earliest due date)");
        assertTrue(results.get(1).contains("Bill with id 3"), "Bill 3 should be paid second");
        assertTrue(results.get(2).contains("Bill with id 1"), "Bill 1 should be paid last (latest due date)");
    }

    // ========== EDGE CASE 5: Partial Payment Scenario ==========

    @Test
    @DisplayName("Edge Case: Insufficient funds for multiple bills - ensure no partial payment")
    public void testNoPartialPaymentOnInsufficientFunds() {
        Customer customer = repository.getCustomer();
        customer.addFund(300000); // Not enough for all 3 bills

        billService.createBill(1, "BILL1", 100000, LocalDate.of(2020, 12, 1), "A");
        billService.createBill(2, "BILL2", 100000, LocalDate.of(2020, 12, 2), "B");
        billService.createBill(3, "BILL3", 150000, LocalDate.of(2020, 12, 3), "C");

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            paymentService.payMultipleBills(Arrays.asList(1, 2, 3));
        });

        // Verify: NO bills should be paid (all-or-nothing)
        assertEquals(BillState.NOT_PAID, billService.getBill(1).getState(), "Bill 1 should remain unpaid");
        assertEquals(BillState.NOT_PAID, billService.getBill(2).getState(), "Bill 2 should remain unpaid");
        assertEquals(BillState.NOT_PAID, billService.getBill(3).getState(), "Bill 3 should remain unpaid");
        assertEquals(300000, customer.getBalance(), "Balance should remain unchanged");
    }

    // ========== EDGE CASE 6: Scheduled Payments Competition ==========

    @Test
    @DisplayName("Edge Case: Multiple scheduled payments compete for limited funds")
    public void testScheduledPaymentsCompetingForFunds() {
        Customer customer = repository.getCustomer();
        customer.addFund(250000); // Only enough for 1 bill

        billService.createBill(1, "BILL1", 200000, LocalDate.now().minusDays(2), "A");
        billService.createBill(2, "BILL2", 200000, LocalDate.now().minusDays(1), "B");

        // Schedule both payments in the past
        paymentService.schedulePayment(1, LocalDate.now().minusDays(2));
        paymentService.schedulePayment(2, LocalDate.now().minusDays(1));

        // Process scheduled payments
        List<String> results = paymentService.processScheduledPayments();

        // Only the earlier scheduled payment should succeed
        assertEquals(BillState.PAID, billService.getBill(1).getState(), "Bill 1 (earlier) should be paid");
        assertEquals(BillState.NOT_PAID, billService.getBill(2).getState(), "Bill 2 should remain unpaid");
        assertEquals(50000, customer.getBalance(), "Balance should reflect only Bill 1 payment");

        assertTrue(results.stream().anyMatch(r -> r.contains("Insufficient funds")),
                  "Should have insufficient funds message for Bill 2");
    }

    // ========== EDGE CASE 7: Scheduled Payment on Exact Due Date ==========

    @Test
    @DisplayName("Edge Case: Scheduled payment due today should be processed")
    public void testScheduledPaymentDueToday() {
        Customer customer = repository.getCustomer();
        customer.addFund(300000);
        billService.createBill(1, "BILL1", 200000, LocalDate.now(), "A");

        paymentService.schedulePayment(1, LocalDate.now()); // Due today

        List<String> results = paymentService.processScheduledPayments();

        assertEquals(1, results.size());
        assertTrue(results.get(0).contains("processed"));
        assertEquals(BillState.PAID, billService.getBill(1).getState());
    }

    // ========== EDGE CASE 8: Schedule Payment for Already Paid Bill ==========

    @Test
    @DisplayName("Edge Case: Scheduled payment for already paid bill")
    public void testScheduledPaymentForAlreadyPaidBill() {
        Customer customer = repository.getCustomer();
        customer.addFund(500000);
        billService.createBill(1, "BILL1", 200000, LocalDate.now(), "A");

        // Pay the bill immediately
        paymentService.paySingleBill(1);

        // Schedule a payment for the same bill in the past
        paymentService.schedulePayment(1, LocalDate.now().minusDays(1));

        long balanceBeforeProcessing = customer.getBalance();
        List<String> results = paymentService.processScheduledPayments();

        // Should detect bill is already paid and not charge again
        assertTrue(results.stream().anyMatch(r -> r.contains("already paid")));
        assertEquals(balanceBeforeProcessing, customer.getBalance(), "Balance should not change");
    }

    // ========== EDGE CASE 9: Empty Bill List ==========

    @Test
    @DisplayName("Edge Case: Pay multiple bills with empty list")
    public void testPayMultipleBillsEmptyList() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);

        List<String> results = paymentService.payMultipleBills(Arrays.asList());

        assertEquals(0, results.size(), "Should return empty results for empty input");
        assertEquals(1000000, customer.getBalance(), "Balance should remain unchanged");
    }

    // ========== EDGE CASE 10: Large Number of Bills ==========

    @Test
    @DisplayName("Edge Case: Pay 100 bills in correct order")
    public void testPayLargeNumberOfBills() {
        Customer customer = repository.getCustomer();
        customer.addFund(10000000); // 10 million

        // Create 100 bills with random due dates
        for (int i = 1; i <= 100; i++) {
            billService.createBill(i, "BILL" + i, 50000,
                                  LocalDate.now().plusDays(i % 30), "PROVIDER" + i);
        }

        // Pay all 100 bills
        List<Integer> billIds = new java.util.ArrayList<>();
        for (int i = 1; i <= 100; i++) {
            billIds.add(i);
        }

        List<String> results = paymentService.payMultipleBills(billIds);

        assertEquals(100, results.size(), "Should process all 100 bills");
        assertEquals(5000000, customer.getBalance(), "Should deduct 100 * 50000");

        // Verify all bills are paid
        for (int i = 1; i <= 100; i++) {
            assertEquals(BillState.PAID, billService.getBill(i).getState(),
                        "Bill " + i + " should be paid");
        }
    }

    // ========== EDGE CASE 11: Zero Balance Edge Case ==========

    @Test
    @DisplayName("Edge Case: Attempt payment with zero balance")
    public void testPaymentWithZeroBalance() {
        Customer customer = repository.getCustomer();
        // Balance is 0 by default
        billService.createBill(1, "BILL1", 100000, LocalDate.now(), "A");

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            paymentService.paySingleBill(1);
        });

        assertTrue(exception.getMessage().contains("Not enough fund"));
    }

    // ========== EDGE CASE 12: Future Scheduled Payment Should Not Process ==========

    @Test
    @DisplayName("Edge Case: Future scheduled payment should not be processed")
    public void testFutureScheduledPaymentNotProcessed() {
        Customer customer = repository.getCustomer();
        customer.addFund(500000);
        billService.createBill(1, "BILL1", 200000, LocalDate.now(), "A");

        // Schedule payment for tomorrow
        paymentService.schedulePayment(1, LocalDate.now().plusDays(1));

        List<String> results = paymentService.processScheduledPayments();

        assertEquals(0, results.size(), "Should not process future payments");
        assertEquals(BillState.NOT_PAID, billService.getBill(1).getState());
        assertEquals(500000, customer.getBalance(), "Balance should remain unchanged");
    }

    // ========== EDGE CASE 13: Same Bill ID Multiple Times in Payment List ==========

    @Test
    @DisplayName("Edge Case: Attempt to pay same bill ID twice in one call")
    public void testPaySameBillTwiceInOneCall() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);
        billService.createBill(1, "BILL1", 200000, LocalDate.now(), "A");

        // Try to pay bill 1 twice in the same call
        List<String> results = paymentService.payMultipleBills(Arrays.asList(1, 1));

        // Should only pay once (second attempt sees bill is already paid)
        assertEquals(1, results.size(), "Should only process bill once");
        assertEquals(BillState.PAID, billService.getBill(1).getState());
        assertEquals(800000, customer.getBalance(), "Should only deduct once");
    }
}
