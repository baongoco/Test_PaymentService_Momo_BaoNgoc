package com.momo.billpayment.service;

import com.momo.billpayment.model.Bill;
import com.momo.billpayment.model.BillState;
import com.momo.billpayment.model.Customer;
import com.momo.billpayment.repository.DataRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class PaymentServiceTest {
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

    @Test
    public void testPaySingleBillSuccess() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);

        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");

        paymentService.paySingleBill(1);

        assertEquals(800000, customer.getBalance());
        Bill bill = billService.getBill(1);
        assertEquals(BillState.PAID, bill.getState());
    }

    @Test
    public void testPaySingleBillInsufficientFunds() {
        Customer customer = repository.getCustomer();
        customer.addFund(100000);

        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");

        assertThrows(IllegalStateException.class, () -> paymentService.paySingleBill(1));
    }

    @Test
    public void testPaySingleBillNotFound() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);

        assertThrows(IllegalArgumentException.class, () -> paymentService.paySingleBill(999));
    }

    @Test
    public void testPayMultipleBillsSuccess() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);

        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        billService.createBill(2, "WATER", 175000, LocalDate.of(2020, 10, 30), "SAVACO HCMC");

        List<String> results = paymentService.payMultipleBills(Arrays.asList(1, 2));

        assertEquals(2, results.size());
        assertEquals(625000, customer.getBalance());
        assertEquals(BillState.PAID, billService.getBill(1).getState());
        assertEquals(BillState.PAID, billService.getBill(2).getState());
    }

    @Test
    public void testPayMultipleBillsInsufficientFunds() {
        Customer customer = repository.getCustomer();
        customer.addFund(300000);

        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        billService.createBill(2, "WATER", 175000, LocalDate.of(2020, 10, 30), "SAVACO HCMC");

        assertThrows(IllegalStateException.class, () ->
            paymentService.payMultipleBills(Arrays.asList(1, 2)));
    }

    @Test
    public void testPayMultipleBillsPrioritizedByDueDate() {
        Customer customer = repository.getCustomer();
        customer.addFund(1000000);

        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 30), "EVN HCMC");
        billService.createBill(2, "WATER", 175000, LocalDate.of(2020, 10, 25), "SAVACO HCMC");

        List<String> results = paymentService.payMultipleBills(Arrays.asList(1, 2));

        assertTrue(results.get(0).contains("Bill with id 2"));
        assertTrue(results.get(1).contains("Bill with id 1"));
    }

    @Test
    public void testSchedulePayment() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");

        LocalDate scheduledDate = LocalDate.of(2020, 10, 28);
        paymentService.schedulePayment(1, scheduledDate);

        assertEquals(1, paymentService.getAllPayments().size());
    }
}
