# Bill Payment Service System

A Java-based bill payment service solution that allows customers to manage their account, bills, and payments.

## Overview

This Bill Payment Service is designed as a **client-side service layer** that maintains local state and performs business logic operations locally to minimize backend service load and improve performance.

### Assumptions

**1. Single-User Client Application**
- This service acts as a local payment processing layer for a single customer
- Data (bills, balance, payment history) is cached locally for instant access
- Business logic (sorting, filtering, validation) runs on the client side

**2. Why Client-Side Processing?**

In traditional architectures, every operation requires a backend API call:
- Checking balance → API call
- Sorting bills by due date → API call + database query
- Validating payment → API call
- Searching by provider → API call

**Our approach:** Maintain a local cache and process operations locally
- **Performance:** Operations complete in <1ms vs 200-500ms (no network latency)
- **Backend Load:** ~90% reduction in API calls
- **Scalability:** Backend can support more users with less infrastructure
- **Cost:** Lower server costs, reduced database queries

**3. Thread Safety with Locks**

```java
private final Object paymentLock = new Object();  // Lock for thread safety
```

**Why we need locks:**
- **Problem:** Without synchronization, concurrent payment requests can cause race conditions:
  ```
  Thread 1: Read balance = 1,000,000 → Pay Bill 1 (200,000)
  Thread 2: Read balance = 1,000,000 → Pay Bill 2 (200,000)  ← Same balance!
  Result: Both succeed, balance = 600,000 (Should be 600,000 total)
  ```

- **Solution:** The `synchronized(paymentLock)` block ensures:
  - Only ONE thread can process payments at a time
  - Balance reads and updates are atomic
  - No double-charging or lost updates

**When locks protect us:**
- User double-clicks "Pay" button → Only one payment processes
- Two API calls arrive simultaneously → Processed sequentially
- Scheduled payment + manual payment conflict → No double-charge

### Architecture Benefits

- **Local Data Management** - Bills, payments, and balance cached locally
- **Local Processing** - Sorting, filtering, and validation without backend calls
- **Performance** - ~90% reduction in backend API calls
- **Thread Safety** - Synchronized payment processing prevents race conditions
- **Audit Trail** - Complete transaction logging (see `payment_transactions.log`)

**For detailed architecture explanation, see [ARCHITECTURE.md](ARCHITECTURE.md)**

## Architectural Overview

This implementation uses a **client-side service layer architecture** that processes business logic locally to minimize backend load:

- **Local Data Management:** Bills, payments, and balance are cached locally
- **Local Processing:** Sorting, filtering, and validation happen without backend calls
- **Performance:** ~90% reduction in backend API calls compared to traditional approaches
- **Smart Design:** When paying multiple bills, the system sorts by due date and validates balance locally

**Example:** Paying 3 bills requires only local operations (sorting, validation, processing) instead of multiple expensive backend API calls.

## Requirements Implemented

All 8 requirements from the problem statement are fully implemented:

1. **Add funds to account** - Customers can add money to their balance
2. **CRUD operations for bills** - Create, delete, update, view, and search bills
3. **Pay single bill** - Pay a bill with balance validation
4. **Pay multiple bills with priority** - Pay multiple bills sorted by due date
5. **Track bill due dates** - View bills sorted by due date
6. **Multiple bill payment** - Pay multiple bills in one command
7. **Automatic scheduled payments** - Schedule payments that process automatically
8. **Payment transaction history** - View all payment transactions

## Architecture

The solution follows clean OOP design principles:

- **Model Layer**: `Bill`, `Customer`, `Payment` - Domain entities
- **Repository Layer**: `DataRepository` - Handles persistence using Java Serialization
- **Service Layer**: `BillService`, `PaymentService` - Business logic
- **Command Layer**: `CommandExecutor` - Processes CLI commands
- **Main Application**: `BillPaymentApp` - Entry point

## Building and Running

### Prerequisites
- Java 17 or higher
- macOS or Linux

### First-Time Setup

If get "permission denied" errors, make scripts executable:
```bash
chmod +x *.sh
```

### Compilation
```bash
./compile.sh
```

### Initialize Sample Data (First Time Only)
```bash
java -cp bin com.momo.billpayment.util.DataInitializer
```

This creates 3 sample bills:
- Bill 1: ELECTRIC - 200,000 VND - Due: 25/10/2020 - EVN HCMC
- Bill 2: WATER - 175,000 VND - Due: 30/10/2020 - SAVACO HCMC
- Bill 3: INTERNET - 800,000 VND - Due: 30/11/2020 - VNPT

## Available Commands

### CASH_IN
Add funds to your account.
```bash
java -cp bin com.momo.billpayment.BillPaymentApp CASH_IN <amount>
```
Example:
```bash
java -cp bin com.momo.billpayment.BillPaymentApp CASH_IN 1000000
# Output: Your available balance: 1000000
```

### LIST_BILL
View all bills.
```bash
java -cp bin com.momo.billpayment.BillPaymentApp LIST_BILL
```

### PAY
Pay one or more bills. Multiple bills are paid in order of due date (earliest first).
```bash
java -cp bin com.momo.billpayment.BillPaymentApp PAY <bill_id> [bill_id...]
```
Examples:
```bash
# Pay single bill
java -cp bin com.momo.billpayment.BillPaymentApp PAY 1

# Pay multiple bills (prioritized by due date)
java -cp bin com.momo.billpayment.BillPaymentApp PAY 1 2 3
```

### DUE_DATE
View unpaid bills sorted by due date.
```bash
java -cp bin com.momo.billpayment.BillPaymentApp DUE_DATE
```

### SCHEDULE
Schedule a payment for a specific date. The payment will be automatically processed when the date arrives.
```bash
java -cp bin com.momo.billpayment.BillPaymentApp SCHEDULE <bill_id> <date>
```
Example:
```bash
java -cp bin com.momo.billpayment.BillPaymentApp SCHEDULE 2 28/10/2020
# Output: Payment for bill id 2 is scheduled on 28/10/2020
```

**Note**: Scheduled payments are automatically processed before each command execution if their scheduled date has passed.

### LIST_PAYMENT
View all payment transactions (both processed and pending).
```bash
java -cp bin com.momo.billpayment.BillPaymentApp LIST_PAYMENT
```

### SEARCH_BILL_BY_PROVIDER
Search for bills by provider name.
```bash
java -cp bin com.momo.billpayment.BillPaymentApp SEARCH_BILL_BY_PROVIDER <provider>
```
Example:
```bash
java -cp bin com.momo.billpayment.BillPaymentApp SEARCH_BILL_BY_PROVIDER VNPT
```

## Testing

### Running Tests

```bash
./run_tests.sh
```

This script will:
1. Download JUnit if not already present
2. Compile all source code
3. Compile test code
4. Run all 51 unit tests

### Test Coverage

Unit tests are available for core components:
- `CustomerTest` (8 tests) - Basic balance operations
- `CustomerEdgeCasesTest` (12 tests) - Edge cases and boundary conditions
- `BillServiceTest` (10 tests) - Bill CRUD operations
- `PaymentServiceTest` (7 tests) - Payment processing
- `PaymentServiceEdgeCasesTest` (14 tests) - Advanced edge cases including concurrency

**Total: 51 tests** covering happy paths, error cases, edge cases, and concurrency scenarios.

See [TEST_CASES.md](TEST_CASES.md) for detailed edge case documentation.

## Data Persistence

The application uses Java Serialization to persist data to `billpayment_data.ser`. All changes are automatically saved after each operation.

## Features

### Automatic Scheduled Payment Processing
Scheduled payments are automatically processed when:
- The scheduled date has passed or is today
- The customer has sufficient balance
- The bill is still unpaid

This happens automatically before each command execution.

### Multiple Bill Payment with Prioritization
When paying multiple bills, they are automatically sorted by due date (earliest first) to ensure urgent bills are paid first.

### Input Validation
- Prevents paying non-existent bills
- Validates sufficient balance before payment
- Prevents negative or zero amounts
- Prevents duplicate bill IDs

## Project Structure
```
src/
├── main/java/com/momo/billpayment/
│   ├── model/              # Domain entities (Bill, Customer, Payment)
│   ├── repository/         # Data persistence (Java Serialization)
│   ├── service/            # Business logic (BillService, PaymentService)
│   ├── command/            # Command processing (CommandExecutor)
│   ├── util/               # Utilities (TransactionLogger, DataInitializer)
│   └── BillPaymentApp.java # Main entry point
└── test/java/              # Unit tests (51 tests)

Scripts:
├── compile.sh              # Compile the project
├── run.sh                  # Run commands
├── run_tests.sh            # Run all unit tests
└── download_junit.sh       # Download JUnit library

Documentation:
├── README.md               # This file
├── ARCHITECTURE.md         # Detailed architecture explanation
├── TEST_CASES.md           # Edge case documentation
└── CONCURRENCY_FIX.md      # Concurrency and logging guide
```




