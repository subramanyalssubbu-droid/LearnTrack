package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.interfaces.Payable;
import com.airtribe.meditrack.util.Validator;
import java.math.BigDecimal;
import java.math.RoundingMode;

public abstract class Bill implements Payable {
    protected final String appointmentId;
    protected final BigDecimal bookedFee;

    protected Bill(String appointmentId, BigDecimal bookedFee) {
        this.appointmentId = Validator.id(appointmentId);
        this.bookedFee = Validator.fee(bookedFee);
    }

    protected final BillSummary summary(BillType type, BigDecimal subtotal) {
        BigDecimal rounded = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = rounded.multiply(Constants.TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        return new BillSummary(appointmentId, type, currency(), rounded, tax, rounded.add(tax));
    }
}
