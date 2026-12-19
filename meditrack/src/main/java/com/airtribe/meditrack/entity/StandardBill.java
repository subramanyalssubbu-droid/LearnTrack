package com.airtribe.meditrack.entity;

import java.math.BigDecimal;

public final class StandardBill extends Bill {
    public StandardBill(String appointmentId, BigDecimal bookedFee) { super(appointmentId, bookedFee); }
    @Override public BillSummary generateBill() { return summary(BillType.STANDARD, bookedFee); }
}
