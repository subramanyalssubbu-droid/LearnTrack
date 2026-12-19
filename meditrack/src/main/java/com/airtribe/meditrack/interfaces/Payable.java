package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.entity.BillSummary;
import java.math.BigDecimal;

public interface Payable {
    BillSummary generateBill();
    default String currency() { return "INR"; }
}
