package com.airtribe.meditrack.constants;

import java.math.BigDecimal;

public final class Constants {
    public static final String APP_NAME;
    /** Illustrative course-project tax rate, not an invoicing rule. */
    public static final BigDecimal TAX_RATE = new BigDecimal("0.18");
    public static final String DATE_TIME_PATTERN = "uuuu-MM-dd HH:mm";

    public static final java.nio.file.Path REPORT_PATH = java.nio.file.Path.of("build", "appointment-counts.csv");

    static { APP_NAME = "MediTrack"; }
    private Constants() { }
}
