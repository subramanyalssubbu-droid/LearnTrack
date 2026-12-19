package com.airtribe.meditrack.entity;

import java.math.BigDecimal;

/** All components are immutable; no setters are exposed. */
public record BillSummary(String appointmentId, BillType type, String currency,
                          BigDecimal subtotal, BigDecimal tax, BigDecimal total) {
    public String describe() {
        return "Bill for " + appointmentId + " (" + type + ") | " + currency + " " + subtotal
                + " + tax " + tax + " = " + total;
    }
}
