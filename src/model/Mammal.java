package model;

import enums.AnimalType;

public class Mammal extends Animal {
    public Mammal(String species) {
        super(AnimalType.MAMMAL, species);
    }

    @Override
    public String getRequiredSkill() {
        return "mammal handling";
    }

    @Override
    public String getHandlingAdvice() {
        return "Keep your distance, wear gloves and use a sturdy carrier.";
    }
}
