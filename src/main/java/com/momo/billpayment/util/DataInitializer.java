package com.momo.billpayment.util;

import com.momo.billpayment.model.BillState;
import com.momo.billpayment.repository.DataRepository;
import com.momo.billpayment.service.BillService;

import java.time.LocalDate;

public class DataInitializer {
    public static void initializeSampleData() {
        DataRepository repository = new DataRepository();
        BillService billService = new BillService(repository);

        if (repository.getBills().isEmpty()) {
            billService.createBill(1, "ELECTRIC", 200000, LocalDate.of(2020, 10, 25), "EVN HCMC");
            billService.createBill(2, "WATER", 175000, LocalDate.of(2020, 10, 30), "SAVACO HCMC");
            billService.createBill(3, "INTERNET", 800000, LocalDate.of(2020, 11, 30), "VNPT");

            System.out.println("Sample bills initialized successfully!");
        } else {
            System.out.println("Bills already exist. Skipping initialization.");
        }
    }

    public static void main(String[] args) {
        initializeSampleData();
    }
}
