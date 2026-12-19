package com.airtribe.meditrack.util;

import com.airtribe.meditrack.entity.*;
import java.math.BigDecimal;

public final class BillFactory {
    private BillFactory() { }

    public static Bill create(BillType type, String appointmentId, BigDecimal bookedFee) {
        return switch (Validator.present(type, "Bill type")) {
            case STANDARD -> new StandardBill(appointmentId, bookedFee);
            case FOLLOW_UP -> new FollowUpBill(appointmentId, bookedFee);
        };
    }
}
