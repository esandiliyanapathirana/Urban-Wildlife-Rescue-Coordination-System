package service;

import ExceptionClasses.InvalidPriorityException;
import enums.PriorityLevel;
import model.RescueIncident;

// Calculates the priority score and category of an incident.
public class PriorityCalculator {

    private static final String[] HIGH_RISK_PLACES = {"road", "highway", "junction", "railway"};
    private static final String[] MEDIUM_RISK_PLACES = {"river", "canal", "drain", "rooftop", "roof", "tree"};

    //score = condition*10 + danger(30) + animals(max 5)*4 + environment risk*5  (max 95)
    public int calculateScore(RescueIncident incident) {
        int score = incident.getCondition().getScore() * 10;
        if (incident.isImmediateDanger()) {
            score += 30;
        }
        score += Math.min(incident.getAnimalCount(), 5) * 4;
        score += getEnvironmentRisk(incident.getLocation()) * 5;
        return score;
    }

    // Turns the score into a level. 70 and above is Critical, 50 to 69 is High, 30 to 49 is Medium, below 30 is Low.
    public PriorityLevel classify(int score) {
        if (score >= 70) return PriorityLevel.CRITICAL;
        if (score >= 50) return PriorityLevel.HIGH;
        if (score >= 30) return PriorityLevel.MEDIUM;
        return PriorityLevel.LOW;
    }

    // Calculates the score and stores score + level inside the incident.
    public void assess(RescueIncident incident) throws InvalidPriorityException {
        if (incident.getCondition() == null || incident.getLocation() == null
                || incident.getLocation().isBlank() || incident.getAnimalCount() < 1) {
            throw new InvalidPriorityException("Priority cannot be worked out: condition, location or number of animals is not usable");
        }
        int score = calculateScore(incident);
        incident.setPriority(score, classify(score));
    }

    // 3 = dangerous place, 2 = risky place, 1 = normal place
    private int getEnvironmentRisk(String location) {
        String text = location.toLowerCase();
        for (String word : HIGH_RISK_PLACES) {
            if (text.contains(word)) return 3;
        }
        for (String word : MEDIUM_RISK_PLACES) {
            if (text.contains(word)) return 2;
        }
        return 1;
    }
}
