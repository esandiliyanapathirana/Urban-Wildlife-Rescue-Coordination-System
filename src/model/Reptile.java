package model;

import enums.AnimalType;

public class Reptile extends Animal {
    public Reptile(String species) {
        super(AnimalType.REPTILE, species);
    }

    @Override
    public String getRequiredSkill() {
        return "reptile handling";
    }

    @Override
    public String getHandlingAdvice() {
        return "Use a secure container and never handle unknown species directly.";
    }
}
