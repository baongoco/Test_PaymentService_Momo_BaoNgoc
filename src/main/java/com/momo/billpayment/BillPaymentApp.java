package com.momo.billpayment;

import com.momo.billpayment.command.CommandExecutor;

public class BillPaymentApp {
    public static void main(String[] args) {
        CommandExecutor executor = new CommandExecutor();
        String result = executor.execute(args);
        System.out.println(result);
    }
}
