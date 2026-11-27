package parser;

import java.time.LocalDate;
import java.util.Locale;

public final class RuleBasedTaskParser implements TaskParser {
    @Override
    public ParsedTask parse(String text, String today) {
        String description = text.strip();
        String normalized = description.toLowerCase(Locale.ROOT);
        LocalDate date = LocalDate.parse(today);
        boolean monthly = normalized.contains("every month");
        boolean first = normalized.matches("(?s).*\\b1st\\b.*");
        LocalDate dueDate = null;
        if (normalized.matches("(?s).*\\btomorrow\\b.*")) {
            dueDate = date.plusDays(1);
        } else if (first) {
            dueDate = date.withDayOfMonth(1);
            if (dueDate.isBefore(date)) dueDate = dueDate.plusMonths(1);
        }
        String title = description.replaceFirst("(?i)^remind me to\\s+", "")
                .replaceFirst("(?i)\\s+on the 1st of every month[.!]?$", "")
                .replaceFirst("(?i)\\s+(tomorrow|every month)[.!]?$", "").strip();
        return new ParsedTask(title, description, dueDate == null ? null : dueDate.toString(),
                monthly ? (first ? "Every month on day 1" : "Every month") : null);
    }
}
