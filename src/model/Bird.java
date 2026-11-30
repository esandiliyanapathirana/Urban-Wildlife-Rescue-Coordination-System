package model;

import enums.AnimalType;

public class Bird extends Animal {
    public Bird(String species) {
        super(AnimalType.BIRD, species);
    }

    @Override
    public String getRequiredSkill() {
        return "bird handling";
    }

    @Override
    public String getHandlingAdvice() {
        return "Use a ventilated carrier and keep the bird calm and in the dark.";
    }
}