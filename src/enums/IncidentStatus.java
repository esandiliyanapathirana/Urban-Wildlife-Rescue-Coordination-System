package enums;

import ExceptionClasses.InvalidCsvDataException;

public enum IncidentStatus {
    REPORTED, PENDING_ASSIGNMENT, ASSIGNED, COMPLETED;

    public static IncidentStatus fromString(String text) throws InvalidCsvDataException {
        if (text == null || text.isBlank()) {
            throw new InvalidCsvDataException("Incident status is missing");
        }
        try {
            return IncidentStatus.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidCsvDataException("Invalid incident status: " + text);
        }
    }
}

