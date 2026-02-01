package com.momo.billpayment.repository;

import com.momo.billpayment.model.Bill;
import com.momo.billpayment.model.Customer;
import com.momo.billpayment.model.Payment;

import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

public class DataRepository {
    private static final String DATA_FILE = "billpayment_data.ser";

    private Customer customer;
    private Map<Integer, Bill> bills;
    private List<Payment> payments;
    private int nextPaymentId;

    public DataRepository() {
        this.customer = new Customer();
        this.bills = new HashMap<>();
        this.payments = new ArrayList<>();
        this.nextPaymentId = 1;
        load();
    }

    public Customer getCustomer() {
        return customer;
    }

    public Map<Integer, Bill> getBills() {
        return bills;
    }

    public List<Payment> getPayments() {
        return payments;
    }

    public int getNextPaymentId() {
        return nextPaymentId++;
    }

    public void save() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            DataStore store = new DataStore(customer, bills, payments, nextPaymentId);
            oos.writeObject(store);
        } catch (IOException e) {
            System.err.println("Error saving data: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void load() {
        File file = new File(DATA_FILE);
        if (!file.exists()) {
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(DATA_FILE))) {
            DataStore store = (DataStore) ois.readObject();
            this.customer = store.customer;
            this.bills = store.bills;
            this.payments = store.payments;
            this.nextPaymentId = store.nextPaymentId;
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Error loading data: " + e.getMessage());
        }
    }

    private static class DataStore implements Serializable {
        private static final long serialVersionUID = 1L;

        Customer customer;
        Map<Integer, Bill> bills;
        List<Payment> payments;
        int nextPaymentId;

        DataStore(Customer customer, Map<Integer, Bill> bills, List<Payment> payments, int nextPaymentId) {
            this.customer = customer;
            this.bills = bills;
            this.payments = payments;
            this.nextPaymentId = nextPaymentId;
        }
    }
}
