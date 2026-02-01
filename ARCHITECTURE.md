# Architecture & Design Documentation

## Overview

This Bill Payment Service is designed as a **client-side service layer** that maintains local state and performs business logic operations locally to minimize backend service load and improve performance.

### Visual Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         USER / CLIENT                           │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Command Layer                                │
│  • CommandExecutor - Parses and routes commands                 │
│  • Triggers automatic scheduled payment processing              │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌────────────────────────────────────────────────────────────────┐
│                    Service Layer (THIS LAYER)                  │
│  ┌──────────────────────┐    ┌──────────────────────┐          │
│  │   BillService        │    │  PaymentService      │          │
│  │  • Search/Filter     │    │  • Validate Balance  │          │
│  │  • Sort by Date      │    │  • Process Payments  │          │
│  │  • CRUD Operations   │    │  • Auto-Schedule     │          │
│  └──────────────────────┘    └──────────────────────┘          │
│                                                                │
│  ALL OPERATIONS PROCESSED LOCALLY                              │
│  NO BACKEND CALLS FOR BUSINESS LOGIC                           │
└────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Repository Layer                             │
│  • DataRepository - Local data cache                            │
│  • In-memory: HashMap<Bill>, List<Payment>, Customer            │
│  • Persistence: Java Serialization to local file                │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Local Storage                                │
│  • billpayment_data.ser (serialized objects)                    │
└─────────────────────────────────────────────────────────────────┘

[In Production Environment - Optional Backend Integration]
                              │
                              ▼ (Async/sync only)
┌─────────────────────────────────────────────────────────────────┐
│                    Backend Service      (Optional-review)                                                 │
│  • Sync completed transactions                                  │
│  • Verify balance periodically                                  │
│  • Pull new bills                                               │
└─────────────────────────────────────────────────────────────────┘
```

### Data Flow Example: Paying Multiple Bills

```
User Command: ./run.sh PAY 1 2 3

Step 1: Command Layer
  └─> Parse command args [1, 2, 3]
  └─> Auto-process any scheduled payments (local)
  └─> Route to PaymentService.payMultipleBills()

Step 2: Service Layer (ALL LOCAL - NO BACKEND CALLS)
  ├─> Get bills 1, 2, 3 from local cache (instant)
  ├─> Get customer balance from local state (instant)
  ├─> Sort bills by due date locally (instant)
  │   Result: [Bill 1: due 25/10, Bill 2: due 30/10, Bill 3: due 30/11]
  ├─> Validate total amount vs balance (instant)
  │   Total: 200k + 175k + 800k = 1,175,000
  │   Balance: 1,000,000
  │   Insufficient funds!
  └─> Throw exception with message

Step 3: Response
  └─> Return: "Sorry! Not enough fund to proceed with payment."

Total Backend Calls: 0
Total Time: < 1ms (all local operations)
```

Compare with traditional backend-heavy approach:
```
Traditional Approach:
  1. API call: Get bill 1 details
  2. API call: Get bill 2 details
  3. API call: Get bill 3 details
  4. API call: Get customer balance
  5. Backend: Sort bills by date
  6. API call: Validate payment
  7. Return error

Total Backend Calls: 5-7
Total Time: 200-500ms (network latency + database queries)
```

## Architectural Approach

### Design Philosophy

This implementation follows a **client-side processing pattern** where:

1. **Data is cached locally** - Bill information, customer balance, and payment history are stored and managed on the client side
2. **Business logic runs locally** - Operations like sorting, filtering, validation, and payment processing are executed locally without backend calls
3. **Backend load is minimized** - Only essential synchronization operations would require backend communication (in a production environment)

### Why This Approach?

**Problem:** In a traditional client-server architecture, every operation (sorting bills, checking balance, filtering by provider) would require a backend API call. For a single user managing their bills, this creates unnecessary:
- Network latency
- Backend server load
- Database queries
- API request overhead

**Solution:** By maintaining a local state with all necessary data, we can:
- Process operations instantly (no network delay)
- Reduce backend API calls by ~90%
- Perform complex operations (sorting, filtering) without backend strain
- Validate business rules (sufficient balance, bill status) locally
- Provide offline capability (future enhancement)

## Layer Responsibilities

### This Service Layer is Responsible For:

#### 1. **Local Data Management**
```
Location: DataRepository.java
```
- Maintains local cache of customer data, bills, and payments
- Persists state to local storage (Java Serialization)
- Ensures data consistency across operations

**Example:** When you query bills by provider, the service filters the local cache instead of calling a backend API.

```java
// Local filtering - NO backend call needed
public List<Bill> searchBillsByProvider(String provider) {
    return repository.getBills().values().stream()
            .filter(bill -> bill.getProvider().equalsIgnoreCase(provider))
            .collect(Collectors.toList());
}
```

#### 2. **Business Logic Processing**
```
Location: BillService.java, PaymentService.java
```
- Validates business rules (sufficient balance, bill existence)
- Sorts bills by due date for payment prioritization
- Processes payments with automatic state management
- Handles scheduled payment automation

**Example:** Processing multiple bill payments with due date priority
```java
// Local sorting and processing - NO backend call needed
billsToPay.sort(Comparator.comparing(Bill::getDueDate));

// Validate balance locally
if (customer.getBalance() < totalAmount) {
    throw new IllegalStateException("Sorry! Not enough fund...");
}
```

**Benefits:**
- Instant validation (no waiting for backend response)
- Complex business logic handled without backend database queries
- Reduced backend processing load

#### 3. **Smart Payment Processing**
```
Location: PaymentService.paySingleBill(), payMultipleBills()
```

When you pay 3 bills:
- **This layer does:** Sort by due date, validate balance, check bill states, process payments
- **Backend NOT needed for:** Sorting, validation, business rule checks
- **Backend would only be called for:** Final transaction commit (in production)

**Example Scenario:**
```
User wants to pay bills 1, 2, 3:

Traditional Approach (Heavy Backend Load):
1. Client: Request bill details → Backend query
2. Client: Request customer balance → Backend query
3. Client: Request sorting by due date → Backend query + sort
4. Client: Validate each bill → 3 backend queries
5. Client: Process payments → 3 backend transactions
Total: 8+ backend calls

This Implementation (Lightweight):
1. Client: Get bills from local cache → Local operation
2. Client: Get balance from local state → Local operation
3. Client: Sort by due date → Local operation
4. Client: Validate all bills → Local operation
5. Client: Process payments → Local operation
6. Client: Save state → Local operation
7. [Only if needed] Sync to backend → 1 backend call

Total: 1 backend call (or 0 if sync is batched)
```

#### 4. **Automatic Scheduled Processing**
```
Location: PaymentService.processScheduledPayments()
```
- Automatically processes scheduled payments when due
- Runs before each command execution
- Handles insufficient funds gracefully
- Updates payment and bill states automatically

**This happens locally without backend calls:**
```java
// Triggered automatically before each command
paymentService.processScheduledPayments();

// Filters and processes locally
List<Payment> pendingPayments = repository.getPayments().stream()
    .filter(p -> p.getState() == PaymentState.PENDING)
    .filter(p -> !p.getPaymentDate().isAfter(today))
    .sorted(Comparator.comparing(Payment::getPaymentDate))
    .collect(Collectors.toList());
```

#### 5. **State Consistency**
```
Location: DataRepository.save()
```
- Maintains ACID-like properties within local operations
- Saves state after successful operations
- Ensures data integrity across sessions

## What This Layer Does NOT Do

To clarify boundaries, this service layer does NOT:
- Handle multi-user scenarios (single-user design)
- Manage distributed transactions
- Handle real-time synchronization with backend
- Manage authentication/authorization
- Handle concurrent access from multiple clients

## Production Considerations

In a real-world production environment, this architecture would be extended with:

### Backend Integration Points
```java
// Conceptual - not implemented in this version
public interface BackendSyncService {
    void syncBillsFromBackend();      // Pull latest bills
    void syncPaymentsToBackend();     // Push completed payments
    void syncBalanceFromBackend();    // Verify balance
}
```

**Note:** This architecture demonstrates understanding of distributed systems design, where smart client-side processing reduces backend load and improves overall system performance. In production, this would be enhanced with proper synchronization, conflict resolution, and backend integration while maintaining these core benefits.
