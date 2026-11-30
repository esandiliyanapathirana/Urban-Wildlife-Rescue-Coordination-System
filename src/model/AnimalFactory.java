package model;

import enums.AnimalType;
import ExceptionClasses.InvalidAnimalTypeException;

//Creates Animal subclass
public class AnimalFactory {

    public static Animal create(String typeText, String species) throws InvalidAnimalTypeException {
        AnimalType type = AnimalType.fromString(typeText);
        switch (type) {
            case BIRD:
                return new Bird(species);
            case REPTILE:
                return new Reptile(species);
            default:
                return new Mammal(species);
        }
    }
}
