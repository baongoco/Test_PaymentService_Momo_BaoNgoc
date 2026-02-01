package com.momo.billpayment.service;

import com.momo.billpayment.model.Bill;
import com.momo.billpayment.model.BillState;
import com.momo.billpayment.repository.DataRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.time.LocalDate;
import java.util.List;

public class BillServiceTest {
    private DataRepository repository;
    private BillService billService;

    @BeforeEach
    public void setUp() {
        deleteDataFile();
        repository = new DataRepository();
        billService = new BillService(repository);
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
    public void testCreateBill() {
        Bill bill = billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        assertNotNull(bill);
        assertEquals(1, bill.getId());
        assertEquals("ELECTRIC", bill.getType());
        assertEquals(200000, bill.getAmount());
        assertEquals(BillState.NOT_PAID, bill.getState());
    }

    @Test
    public void testCreateDuplicateBill() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        assertThrows(IllegalArgumentException.class, () ->
            billService.createBill(1, "WATER", 150000, LocalDate.of(2020, 10, 30), "SAVACO"));
    }

    @Test
    public void testGetBill() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        Bill bill = billService.getBill(1);
        assertNotNull(bill);
        assertEquals(1, bill.getId());
    }

    @Test
    public void testGetNonExistentBill() {
        Bill bill = billService.getBill(999);
        assertNull(bill);
    }

    @Test
    public void testDeleteBill() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        billService.deleteBill(1);
        assertNull(billService.getBill(1));
    }

    @Test
    public void testDeleteNonExistentBill() {
        assertThrows(IllegalArgumentException.class, () -> billService.deleteBill(999));
    }

    @Test
    public void testUpdateBill() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        billService.updateBill(1, "ELECTRIC", 250000, LocalDate.of(2020, 10, 26), "EVN HN");

        Bill bill = billService.getBill(1);
        assertEquals(250000, bill.getAmount());
        assertEquals(LocalDate.of(2020, 10, 26), bill.getDueDate());
        assertEquals("EVN HN", bill.getProvider());
    }

    @Test
    public void testGetAllBills() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        billService.createBill(2, "WATER", 175000, LocalDate.of(2020, 10, 30), "SAVACO HCMC");

        List<Bill> bills = billService.getAllBills();
        assertEquals(2, bills.size());
    }

    @Test 
    public void testSearchBillsByProvider() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        billService.createBill(2, "WATER", 175000, LocalDate.of(2020, 10, 30), "SAVACO HCMC");
        billService.createBill(3, "INTERNET", 800000, LocalDate.of(2020, 11, 30), "VNPT");

        List<Bill> bills = billService.searchBillsByProvider("VNPT");
        assertEquals(1, bills.size());
        assertEquals("VNPT", bills.get(0).getProvider());
    }

    @Test
    public void testGetBillsSortedByDueDate() {
        billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
        billService.createBill(2, "WATER", 175000, LocalDate.of(2020, 10, 30), "SAVACO HCMC");
        billService.createBill(3, "INTERNET", 800000, LocalDate.of(2020, 11, 30), "VNPT");

        List<Bill> bills = billService.getBillsSortedByDueDate();
        assertEquals(3, bills.size());
        assertEquals(1, bills.get(0).getId());
        assertEquals(2, bills.get(1).getId());
        assertEquals(3, bills.get(2).getId());
    }
}
