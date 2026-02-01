package com.momo.billpayment.model;

import java.io.Serializable;

public enum BillState implements Serializable {
    NOT_PAID,
    PAID,
    PROCESSING
}
