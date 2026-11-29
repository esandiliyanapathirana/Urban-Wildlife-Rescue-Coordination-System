package enums;

import ExceptionClasses.InvalidPriorityException;

// Priority categories. This is declared in order. So, when sorting Critical comes before Low
public enum PriorityLevel {
    CRITICAL, HIGH, MEDIUM, LOW;

    public static PriorityLevel fromString(String text) throws InvalidPriorityException {
        if (text == null || text.isBlank()) {
            throw new InvalidPriorityException("Priority level is missing");
        }
        try {
            return PriorityLevel.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidPriorityException("Invalid priority level: " + text);
        }
    }
}

