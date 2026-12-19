package com.airtribe.meditrack.entity;

import java.math.BigDecimal;

public final class FollowUpBill extends Bill {
    private static final BigDecimal FOLLOW_UP_RATE = new BigDecimal("0.80");
    public FollowUpBill(String appointmentId, BigDecimal bookedFee) { super(appointmentId, bookedFee); }
    @Override public BillSummary generateBill() {
        return summary(BillType.FOLLOW_UP, bookedFee.multiply(FOLLOW_UP_RATE));
    }
}
