package com.momo.billpayment.util;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Transaction logger for auditing balance changes and payment operations.
 * All methods are synchronized to ensure thread-safe logging.
 */
public class TransactionLogger {
    private static final String LOG_FILE = "payment_transactions.log";
    private static final DateTimeFormatter DATE_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /**
     * Log a successful payment transaction
     */
    public static synchronized void logPayment(
            int billId,
            long amount,
            long balanceBefore,
            long balanceAfter,
            String threadName) {

        String timestamp = LocalDateTime.now().format(DATE_FORMAT);
        String logEntry = String.format(
            "[%s] [Thread: %s] PAYMENT - Bill ID: %d, Amount: %d, " +
            "Balance Before: %d, Balance After: %d%n",
            timestamp, threadName, billId, amount, balanceBefore, balanceAfter
        );

        writeLog(logEntry);
    }

    /**
     * Log multiple bill payments
     */
    public static synchronized void logMultiplePayments(
            int billCount,
            long totalAmount,
            long balanceBefore,
            long balanceAfter,
            String billIds) {

        String timestamp = LocalDateTime.now().format(DATE_FORMAT);
        String threadName = Thread.currentThread().getName();
        String logEntry = String.format(
            "[%s] [Thread: %s] BATCH_PAYMENT - Bills: %s, Count: %d, " +
            "Total Amount: %d, Balance Before: %d, Balance After: %d%n",
            timestamp, threadName, billIds, billCount, totalAmount,
            balanceBefore, balanceAfter
        );

        writeLog(logEntry);
    }

    /**
     * Log scheduled payment processing
     */
    public static synchronized void logScheduledPayment(
            int billId,
            long amount,
            String scheduledDate,
            boolean success) {

        String timestamp = LocalDateTime.now().format(DATE_FORMAT);
        String threadName = Thread.currentThread().getName();
        String status = success ? "SUCCESS" : "FAILED";
        String logEntry = String.format(
            "[%s] [Thread: %s] SCHEDULED_PAYMENT - Bill ID: %d, Amount: %d, " +
            "Scheduled Date: %s, Status: %s%n",
            timestamp, threadName, billId, amount, scheduledDate, status
        );

        writeLog(logEntry);
    }

    /**
     * Log cash-in operations
     */
    public static synchronized void logCashIn(
            long amount,
            long balanceBefore,
            long balanceAfter) {

        String timestamp = LocalDateTime.now().format(DATE_FORMAT);
        String threadName = Thread.currentThread().getName();
        String logEntry = String.format(
            "[%s] [Thread: %s] CASH_IN - Amount: %d, " +
            "Balance Before: %d, Balance After: %d%n",
            timestamp, threadName, amount, balanceBefore, balanceAfter
        );

        writeLog(logEntry);
    }

    /**
     * Log errors and exceptions
     */
    public static synchronized void logError(String operation, String error) {
        String timestamp = LocalDateTime.now().format(DATE_FORMAT);
        String threadName = Thread.currentThread().getName();
        String logEntry = String.format(
            "[%s] [Thread: %s] ERROR - Operation: %s, Error: %s%n",
            timestamp, threadName, operation, error
        );

        writeLog(logEntry);
    }

    /**
     * Log informational messages
     */
    public static synchronized void logInfo(String message) {
        String timestamp = LocalDateTime.now().format(DATE_FORMAT);
        String threadName = Thread.currentThread().getName();
        String logEntry = String.format(
            "[%s] [Thread: %s] INFO - %s%n",
            timestamp, threadName, message
        );

        writeLog(logEntry);
    }

    /**
     * Write log entry to file
     */
    private static void writeLog(String logEntry) {
        try (FileWriter fw = new FileWriter(LOG_FILE, true);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write(logEntry);
            // Also print to console for immediate visibility
            System.out.print(logEntry);
        } catch (IOException e) {
            System.err.println("Failed to write log: " + e.getMessage());
        }
    }

    /**
     * Clear the log file (for testing purposes)
     */
    public static synchronized void clearLog() {
        try (FileWriter fw = new FileWriter(LOG_FILE, false)) {
            // Just open and close to clear the file
        } catch (IOException e) {
            System.err.println("Failed to clear log: " + e.getMessage());
        }
    }
}
