package com.momo.billpayment.command;

import com.momo.billpayment.model.Bill;
import com.momo.billpayment.model.Customer;
import com.momo.billpayment.model.Payment;
import com.momo.billpayment.repository.DataRepository;
import com.momo.billpayment.service.BillService;
import com.momo.billpayment.service.PaymentService;
import com.momo.billpayment.util.TransactionLogger;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CommandExecutor {
    private final DataRepository repository;
    private final BillService billService;
    private final PaymentService paymentService;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public CommandExecutor() {
        this.repository = new DataRepository();
        this.billService = new BillService(repository);
        this.paymentService = new PaymentService(repository, billService);
    }

    public String execute(String[] args) {
        if (args.length == 0) {
            return "No command provided";
        }

        paymentService.processScheduledPayments();

        String command = args[0];

        try {
            switch (command) {
                case "CASH_IN":
                    return executeCashIn(args);
                case "LIST_BILL":
                    return executeListBill();
                case "PAY":
                    return executePay(args);
                case "DUE_DATE":
                    return executeDueDate();
                case "SCHEDULE":
                    return executeSchedule(args);
                case "LIST_PAYMENT":
                    return executeListPayment();
                case "SEARCH_BILL_BY_PROVIDER":
                    return executeSearchByProvider(args);
                default:
                    return "Unknown command: " + command;
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            return e.getMessage();
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private String executeCashIn(String[] args) {
        if (args.length < 2) {
            return "Usage: CASH_IN <amount>";
        }

        try {
            long amount = Long.parseLong(args[1]);
            Customer customer = repository.getCustomer();
            long balanceBefore = customer.getBalance();

            customer.addFund(amount);
            repository.save();

            long balanceAfter = customer.getBalance();

            // Log the cash-in transaction
            TransactionLogger.logCashIn(amount, balanceBefore, balanceAfter);

            return "Your available balance: " + customer.getBalance();
        } catch (Exception e) {
            TransactionLogger.logError("CASH_IN", e.getMessage());
            throw e;
        }
    }

    private String executeListBill() {
        List<Bill> bills = billService.getAllBills();
        if (bills.isEmpty()) {
            return "No bills found";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Bill No.  Type        Amount      Due Date    State       PROVIDER\n");
        for (Bill bill : bills) {
            sb.append(String.format("%-9d %-11s %-11d %-11s %-11s %s\n",
                    bill.getId(),
                    bill.getType(),
                    bill.getAmount(),
                    bill.getDueDate().format(DATE_FORMATTER),
                    bill.getState(),
                    bill.getProvider()));
        }
        return sb.toString().trim();
    }

    private String executePay(String[] args) {
        if (args.length < 2) {
            return "Usage: PAY <bill_id> [bill_id...]";
        }

        List<Integer> billIds = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            billIds.add(Integer.parseInt(args[i]));
        }

        if (billIds.size() == 1) {
            paymentService.paySingleBill(billIds.get(0));
            Customer customer = repository.getCustomer();
            return "Payment has been completed for Bill with id " + billIds.get(0) + ".\n" +
                    "Your current balance is: " + customer.getBalance();
        } else {
            List<String> results = paymentService.payMultipleBills(billIds);
            Customer customer = repository.getCustomer();
            StringBuilder sb = new StringBuilder();
            for (String result : results) {
                sb.append(result).append("\n");
            }
            sb.append("Your current balance is: ").append(customer.getBalance());
            return sb.toString().trim();
        }
    }

    private String executeDueDate() {
        List<Bill> bills = billService.getBillsSortedByDueDate();
        if (bills.isEmpty()) {
            return "No unpaid bills found";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Bill No.  Type        Amount      Due Date    State       PROVIDER\n");
        for (Bill bill : bills) {
            sb.append(String.format("%-9d %-11s %-11d %-11s %-11s %s\n",
                    bill.getId(),
                    bill.getType(),
                    bill.getAmount(),
                    bill.getDueDate().format(DATE_FORMATTER),
                    bill.getState(),
                    bill.getProvider()));
        }
        return sb.toString().trim();
    }

    private String executeSchedule(String[] args) {
        if (args.length < 3) {
            return "Usage: SCHEDULE <bill_id> <date>";
        }

        int billId = Integer.parseInt(args[1]);
        LocalDate scheduledDate = LocalDate.parse(args[2], DATE_FORMATTER);

        paymentService.schedulePayment(billId, scheduledDate);
        return "Payment for bill id " + billId + " is scheduled on " + scheduledDate.format(DATE_FORMATTER);
    }

    private String executeListPayment() {
        List<Payment> payments = paymentService.getAllPayments();
        if (payments.isEmpty()) {
            return "No payments found";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("No.       Amount      Payment Date State       Bill Id\n");
        for (Payment payment : payments) {
            sb.append(String.format("%-9d %-11d %-12s %-11s %d\n",
                    payment.getId(),
                    payment.getAmount(),
                    payment.getPaymentDate().format(DATE_FORMATTER),
                    payment.getState(),
                    payment.getBillId()));
        }
        return sb.toString().trim();
    }

    private String executeSearchByProvider(String[] args) {
        if (args.length < 2) {
            return "Usage: SEARCH_BILL_BY_PROVIDER <provider>";
        }

        String provider = args[1];
        List<Bill> bills = billService.searchBillsByProvider(provider);

        if (bills.isEmpty()) {
            return "No bills found for provider: " + provider;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Bill No.  Type        Amount      Due Date    State       PROVIDER\n");
        for (Bill bill : bills) {
            sb.append(String.format("%-9d %-11s %-11d %-11s %-11s %s\n",
                    bill.getId(),
                    bill.getType(),
                    bill.getAmount(),
                    bill.getDueDate().format(DATE_FORMATTER),
                    bill.getState(),
                    bill.getProvider()));
        }
        return sb.toString().trim();
    }
}
