package enums;

import ExceptionClasses.InvalidAnimalTypeException;

public enum AnimalType {
    BIRD, REPTILE, MAMMAL;

    //Converts text into an AnimalType or throws an exception.

    public static AnimalType fromString(String text) throws InvalidAnimalTypeException {
        if (text == null || text.isBlank()) {
            throw new InvalidAnimalTypeException("Animal type is missing");
        }
        try {
            return AnimalType.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidAnimalTypeException("Invalid animal type: " + text);
        }
    }
}
