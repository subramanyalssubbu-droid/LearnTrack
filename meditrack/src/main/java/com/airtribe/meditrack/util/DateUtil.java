package com.airtribe.meditrack.util;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.exception.InvalidDataException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

public final class DateUtil {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern(Constants.DATE_TIME_PATTERN, Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    private DateUtil() { }

    public static LocalDateTime parse(String text) {
        try { return LocalDateTime.parse(Validator.required(text, "Start time"), FORMATTER); }
        catch (DateTimeParseException e) { throw new InvalidDataException("Use a valid YYYY-MM-DD HH:mm date and time.", e); }
    }

    public static String format(LocalDateTime time) { return FORMATTER.format(time); }
}
