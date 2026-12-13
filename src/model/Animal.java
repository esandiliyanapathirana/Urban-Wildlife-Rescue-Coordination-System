package model;

import enums.AnimalType;

// Common base class for all animals. Bird, Mammal and Reptile extend this class.
public abstract class Animal {
    private final AnimalType type;
    private final String species;

    protected Animal(AnimalType type, String species) {
        this.type = type;
        this.species = (species == null || species.isBlank()) ? "Unknown" : species.trim();
    }

    public AnimalType getType() {
        return type;
    }

    public String getSpecies() {
        return species;
    }

    /** The rescue skill a team needs to handle this kind of animal. */
    public abstract String getRequiredSkill();

    /** Short handling advice for the rescue team. */
    public abstract String getHandlingAdvice();

    @Override
    public String toString() {
        return type + " (" + species + ")";
    }
}