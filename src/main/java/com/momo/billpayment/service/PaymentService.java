package com.momo.billpayment.service;

import com.momo.billpayment.model.Bill;
import com.momo.billpayment.model.BillState;
import com.momo.billpayment.model.Customer;
import com.momo.billpayment.model.Payment;
import com.momo.billpayment.model.PaymentState;
import com.momo.billpayment.repository.DataRepository;
import com.momo.billpayment.util.TransactionLogger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class PaymentService {
    private final DataRepository repository;
    private final BillService billService;
    private final Object paymentLock = new Object();  // Lock for thread safety

    public PaymentService(DataRepository repository, BillService billService) {
        this.repository = repository;
        this.billService = billService;
    }

    public void paySingleBill(int billId) {
        synchronized (paymentLock) {  // Thread-safe payment processing
            try {
                Bill bill = billService.getBill(billId);
                if (bill == null) {
                    TransactionLogger.logError("PAY_BILL_" + billId, "Bill not found");
                    throw new IllegalArgumentException("Sorry! Not found a bill with such id");
                }

                if (bill.getState() == BillState.PAID) {
                    TransactionLogger.logError("PAY_BILL_" + billId, "Bill already paid");
                    throw new IllegalStateException("Bill is already paid");
                }

                Customer customer = repository.getCustomer();
                long balanceBefore = customer.getBalance();

                if (customer.getBalance() < bill.getAmount()) {
                    TransactionLogger.logError("PAY_BILL_" + billId,
                        "Insufficient funds. Required: " + bill.getAmount() + ", Available: " + balanceBefore);
                    throw new IllegalStateException("Sorry! Not enough fund to proceed with payment.");
                }

                // Process payment
                customer.deductBalance(bill.getAmount());
                bill.setState(BillState.PAID);

                long balanceAfter = customer.getBalance();

                Payment payment = new Payment(
                        repository.getNextPaymentId(),
                        bill.getAmount(),
                        LocalDate.now(),
                        PaymentState.PROCESSED,
                        billId
                );
                repository.getPayments().add(payment);
                repository.save();

                // Log successful transaction
                TransactionLogger.logPayment(
                    billId,
                    bill.getAmount(),
                    balanceBefore,
                    balanceAfter,
                    Thread.currentThread().getName()
                );

            } catch (IllegalArgumentException | IllegalStateException e) {
                throw e;  // Re-throw expected exceptions
            } catch (Exception e) {
                TransactionLogger.logError("PAY_BILL_" + billId, "Unexpected error: " + e.getMessage());
                throw new RuntimeException("Payment processing failed", e);
            }
        }
    }

    public List<String> payMultipleBills(List<Integer> billIds) {
        synchronized (paymentLock) {  // Thread-safe batch payment processing
            try {
                List<String> results = new ArrayList<>();
                Customer customer = repository.getCustomer();
                long balanceBefore = customer.getBalance();

                // Use LinkedHashSet to deduplicate while preserving order
                java.util.Set<Integer> uniqueBillIds = new java.util.LinkedHashSet<>(billIds);

                List<Bill> billsToPay = new ArrayList<>();
                for (int billId : uniqueBillIds) {
                    Bill bill = billService.getBill(billId);
                    if (bill == null) {
                        TransactionLogger.logError("PAY_MULTIPLE_BILLS",
                            "Bill not found: " + billId);
                        throw new IllegalArgumentException("Sorry! Not found a bill with such id");
                    }
                    if (bill.getState() == BillState.NOT_PAID) {
                        billsToPay.add(bill);
                    }
                }

                billsToPay.sort(Comparator.comparing(Bill::getDueDate));

                long totalAmount = billsToPay.stream().mapToLong(Bill::getAmount).sum();
                if (customer.getBalance() < totalAmount) {
                    TransactionLogger.logError("PAY_MULTIPLE_BILLS",
                        "Insufficient funds. Required: " + totalAmount + ", Available: " + balanceBefore);
                    throw new IllegalStateException("Sorry! Not enough fund to proceed with payment.");
                }

                // Process all payments
                for (Bill bill : billsToPay) {
                    customer.deductBalance(bill.getAmount());
                    bill.setState(BillState.PAID);

                    Payment payment = new Payment(
                            repository.getNextPaymentId(),
                            bill.getAmount(),
                            LocalDate.now(),
                            PaymentState.PROCESSED,
                            bill.getId()
                    );
                    repository.getPayments().add(payment);
                    results.add("Payment has been completed for Bill with id " + bill.getId() + ".");
                }

                repository.save();

                long balanceAfter = customer.getBalance();

                // Log batch payment
                String billIdsList = billsToPay.stream()
                    .map(b -> String.valueOf(b.getId()))
                    .collect(Collectors.joining(", "));

                TransactionLogger.logMultiplePayments(
                    billsToPay.size(),
                    totalAmount,
                    balanceBefore,
                    balanceAfter,
                    billIdsList
                );

                return results;

            } catch (IllegalArgumentException | IllegalStateException e) {
                throw e;  // Re-throw expected exceptions
            } catch (Exception e) {
                TransactionLogger.logError("PAY_MULTIPLE_BILLS",
                    "Unexpected error: " + e.getMessage());
                throw new RuntimeException("Batch payment processing failed", e);
            }
        }
    }

    public List<Payment> getAllPayments() {
        return new ArrayList<>(repository.getPayments());
    }

    public Payment schedulePayment(int billId, LocalDate scheduledDate) {
        Bill bill = billService.getBill(billId);
        if (bill == null) {
            throw new IllegalArgumentException("Bill with id " + billId + " not found");
        }

        Payment payment = new Payment(
                repository.getNextPaymentId(),
                bill.getAmount(),
                scheduledDate,
                PaymentState.PENDING,
                billId
        );
        repository.getPayments().add(payment);
        repository.save();
        return payment;
    }

    public List<String> processScheduledPayments() {
        List<String> results = new ArrayList<>();
        LocalDate today = LocalDate.now();
        Customer customer = repository.getCustomer();

        List<Payment> pendingPayments = repository.getPayments().stream()
                .filter(p -> p.getState() == PaymentState.PENDING)
                .filter(p -> !p.getPaymentDate().isAfter(today))
                .sorted(Comparator.comparing(Payment::getPaymentDate))
                .collect(Collectors.toList());

        for (Payment payment : pendingPayments) {
            Bill bill = billService.getBill(payment.getBillId());

            if (bill == null) {
                results.add("Bill with id " + payment.getBillId() + " not found for scheduled payment " + payment.getId());
                continue;
            }

            if (bill.getState() == BillState.PAID) {
                payment.setState(PaymentState.PROCESSED);
                results.add("Bill " + bill.getId() + " already paid. Marking scheduled payment as processed.");
                continue;
            }

            if (customer.getBalance() >= bill.getAmount()) {
                customer.deductBalance(bill.getAmount());
                bill.setState(BillState.PAID);
                payment.setState(PaymentState.PROCESSED);
                results.add("Scheduled payment processed for Bill " + bill.getId() + ". Amount: " + bill.getAmount());
            } else {
                results.add("Insufficient funds to process scheduled payment for Bill " + bill.getId());
            }
        }

        if (!results.isEmpty()) {
            repository.save();
        }

        return results;
    }
}
