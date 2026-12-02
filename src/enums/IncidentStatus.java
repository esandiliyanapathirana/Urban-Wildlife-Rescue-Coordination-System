package enums;

import ExceptionClasses.InvalidCsvDataException;

public enum IncidentStatus {
    PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED;

    public static IncidentStatus fromString(String text) throws InvalidCsvDataException {
        if (text == null || text.isBlank()) {
            throw new InvalidCsvDataException("Incident status is missing");
        }
        try {
            return IncidentStatus.valueOf(text.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new InvalidCsvDataException("Invalid incident status: " + text);
        }
    }
}

