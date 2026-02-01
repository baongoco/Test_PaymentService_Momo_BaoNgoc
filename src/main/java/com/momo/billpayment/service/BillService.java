package com.momo.billpayment.service;

import com.momo.billpayment.model.Bill;
import com.momo.billpayment.model.BillState;
import com.momo.billpayment.repository.DataRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Comparator;

public class BillService {
    private final DataRepository repository;

    public BillService(DataRepository repository) {
        this.repository = repository;
    }

    public Bill createBill(int id, String type, long amount, LocalDate dueDate, String provider) {
        Map<Integer, Bill> bills = repository.getBills();
        if (bills.containsKey(id)) {
            throw new IllegalArgumentException("Bill with id " + id + " already exists");
        }

        Bill bill = new Bill(id, type, amount, dueDate, BillState.NOT_PAID, provider);
        bills.put(id, bill);
        repository.save();
        return bill;
    }

    public void deleteBill(int id) {
        Map<Integer, Bill> bills = repository.getBills();
        if (!bills.containsKey(id)) {
            throw new IllegalArgumentException("Bill with id " + id + " not found");
        }
        bills.remove(id);
        repository.save();
    }

    public Bill updateBill(int id, String type, long amount, LocalDate dueDate, String provider) {
        Map<Integer, Bill> bills = repository.getBills();
        Bill bill = bills.get(id);
        if (bill == null) {
            throw new IllegalArgumentException("Bill with id " + id + " not found");
        }

        bill.setType(type);
        bill.setAmount(amount);
        bill.setDueDate(dueDate);
        bill.setProvider(provider);
        repository.save();
        return bill;
    }

    public Bill getBill(int id) {
        return repository.getBills().get(id);
    }

    public List<Bill> getAllBills() {
        return repository.getBills().values().stream()
                .collect(Collectors.toList());
    }

    public List<Bill> getBillsSortedByDueDate() {
        return repository.getBills().values().stream()
                .filter(bill -> bill.getState() == BillState.NOT_PAID)
                .sorted(Comparator.comparing(Bill::getDueDate))
                .collect(Collectors.toList());
    }

    public List<Bill> searchBillsByProvider(String provider) {
        return repository.getBills().values().stream()
                .filter(bill -> bill.getProvider().equalsIgnoreCase(provider))
                .collect(Collectors.toList());
    }
}
