package model;

import enums.AnimalType;
import enums.TeamStatus;
import ExceptionClasses.InvalidTeamException;

import java.util.ArrayList;
import java.util.List;

// A rescue team and its profile (id, members, skills, equipment, status, workload).
public class RescueTeam {
    private final String teamId;
    private final List<String> members;
    private final List<AnimalType> animalCategories;
    private final List<String> skills;
    private final List<Equipment> equipment;
    private TeamStatus status;
    private final int maxIncidents;       // max simultaneous incidents
    private int currentIncidents;         // current workload

    public RescueTeam(String teamId, List<String> members, List<AnimalType> animalCategories,
                      List<String> skills, List<Equipment> equipment,
                      TeamStatus status, int maxIncidents) throws InvalidTeamException {
        if (teamId == null || teamId.isBlank()) {
            throw new InvalidTeamException("Team ID is missing");
        }
        if (members == null || members.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " has no members");
        }
        if (animalCategories == null || animalCategories.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " has no animal categories");
        }
        if (status == null) {
            throw new InvalidTeamException("Team " + teamId + " has no status");
        }
        if (maxIncidents < 1) {
            throw new InvalidTeamException("Team " + teamId + " must handle at least 1 incident");
        }
        this.teamId = teamId.trim();
        this.members = new ArrayList<>(members);
        this.animalCategories = new ArrayList<>(animalCategories);
        this.skills = skills == null ? new ArrayList<>() : new ArrayList<>(skills);
        this.equipment = equipment == null ? new ArrayList<>() : new ArrayList<>(equipment);
        this.status = status;
        this.maxIncidents = maxIncidents;
        this.currentIncidents = 0;
    }

    public boolean canHandle(AnimalType type) {
        return animalCategories.contains(type);
    }

    public boolean hasSkill(String skill) {
        for (String s : skills) {
            if (s.equalsIgnoreCase(skill)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAllEquipment(List<Equipment> required) {
        return equipment.containsAll(required);
    }

    // A team can take a new incident if it is not unavailable and has spare capacity.
    public boolean isAvailable() {
        return status != TeamStatus.UNAVAILABLE && currentIncidents < maxIncidents;
    }

    public synchronized void assignIncident() {
        currentIncidents++;
        status = TeamStatus.ASSIGNED;
    }

    // Frees one slot. The team becomes available again when it has no incidents left.
    public synchronized void completeIncident() {
        if (currentIncidents > 0) {
            currentIncidents--;
        }
        if (currentIncidents == 0 && status == TeamStatus.ASSIGNED) {
            status = TeamStatus.AVAILABLE;
        }
    }

    public String getTeamId() { return teamId; }
    public List<String> getMembers() { return new ArrayList<>(members); }
    public List<AnimalType> getAnimalCategories() { return new ArrayList<>(animalCategories); }
    public List<String> getSkills() { return new ArrayList<>(skills); }
    public List<Equipment> getEquipment() { return new ArrayList<>(equipment); }
    public TeamStatus getStatus() { return status; }
    public int getMaxIncidents() { return maxIncidents; }
    public int getCurrentIncidents() { return currentIncidents; }

    @Override
    public String toString() {
        return teamId + " | " + animalCategories + " | skills=" + skills + " | equipment=" + equipment
                + " | " + status + " | workload " + currentIncidents + "/" + maxIncidents;
    }
}