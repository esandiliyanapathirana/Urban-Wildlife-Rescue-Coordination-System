package enums;

import ExceptionClasses.InvalidTeamException;

public enum TeamStatus {
    AVAILABLE, ASSIGNED, UNAVAILABLE;

    public static TeamStatus fromString(String text) throws InvalidTeamException {
        if (text == null || text.isBlank()) {
            throw new InvalidTeamException("Team status is missing");
        }
        try {
            return TeamStatus.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidTeamException("Invalid team status: " + text);
        }
    }
}
