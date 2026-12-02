package model;

import enums.AnimalCondition;
import enums.IncidentStatus;
import enums.PriorityLevel;
import ExceptionClasses.InvalidPriorityException;
import ExceptionClasses.MissingLocationException;

import java.util.ArrayList;
import java.util.List;

// One reported rescue incident.Incidents can be sorted by priority as it is comparable.
public class RescueIncident implements Comparable<RescueIncident> {
    private final String incidentId;
    private final Animal animal;
    private final AnimalCondition condition;
    private final String location;
    private final int animalCount;
    private final boolean immediateDanger;
    private final List<Equipment> requiredEquipment;
    private final String reporterContact;

    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private String assignedTeamId;

    public RescueIncident(String incidentId, Animal animal, AnimalCondition condition, String location,
                          int animalCount, boolean immediateDanger, List<Equipment> requiredEquipment,
                          String reporterContact) throws MissingLocationException, InvalidPriorityException {
        if (location == null || location.isBlank()) {
            throw new MissingLocationException("Location is missing for incident " + incidentId);
        }
        if (animalCount < 1) {
            throw new InvalidPriorityException("Number of animals must be at least 1");
        }
        if (animal == null || condition == null) {
            throw new InvalidPriorityException("Animal and condition are required");
        }
        this.incidentId = incidentId;
        this.animal = animal;
        this.condition = condition;
        this.location = location.trim();
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.requiredEquipment = requiredEquipment == null ? new ArrayList<>() : new ArrayList<>(requiredEquipment);
        this.reporterContact = reporterContact;
        this.priorityScore = 0;
        this.priorityLevel = PriorityLevel.LOW;
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
        this.assignedTeamId = "";
    }

    //Critical is first; if the level is equal, the higher score comes first.
    @Override
    public int compareTo(RescueIncident other) {
        int byLevel = this.priorityLevel.compareTo(other.priorityLevel);
        if (byLevel != 0) {
            return byLevel;
        }
        return Integer.compare(other.priorityScore, this.priorityScore);
    }

    public void setPriority(int score, PriorityLevel level) {
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    public void setStatus(IncidentStatus status) { this.status = status; }
    public void setAssignedTeamId(String teamId) { this.assignedTeamId = teamId; }

    public String getIncidentId() { return incidentId; }
    public Animal getAnimal() { return animal; }
    public AnimalCondition getCondition() { return condition; }
    public String getLocation() { return location; }
    public int getAnimalCount() { return animalCount; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<Equipment> getRequiredEquipment() { return new ArrayList<>(requiredEquipment); }
    public String getReporterContact() { return reporterContact; }
    public int getPriorityScore() { return priorityScore; }
    public PriorityLevel getPriorityLevel() { return priorityLevel; }
    public IncidentStatus getStatus() { return status; }
    public String getAssignedTeamId() { return assignedTeamId; }

    @Override
    public String toString() {
        return incidentId + " | " + animal + " x" + animalCount + " | " + condition + " | " + location
                + " | danger=" + immediateDanger + " | " + priorityLevel + " (" + priorityScore + ")"
                + " | " + status + (assignedTeamId.isEmpty() ? "" : " -> " + assignedTeamId);
    }
}
