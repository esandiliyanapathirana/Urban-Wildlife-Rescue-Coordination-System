package enums;

import ExceptionClasses.InvalidPriorityException;

// Condition of the reported animal. The score is used in the priority calculation.
public enum AnimalCondition {
    INJURED(3), TRAPPED(2), ABANDONED(2), DISPLACED(1);

    private final int score;

    AnimalCondition(int score) {
        this.score = score;
    }

    public int getScore() {
        return score;
    }

    public static AnimalCondition fromString(String text) throws InvalidPriorityException {
        if (text == null || text.isBlank()) {
            throw new InvalidPriorityException("Animal condition is missing");
        }
        try {
            return AnimalCondition.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidPriorityException("Invalid animal condition: " + text);
        }
    }
}



