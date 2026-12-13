package service;

import enums.IncidentStatus;
import ExceptionClasses.*;
import model.RescueIncident;
import model.RescueTeam;
import util.AppLogger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//Manages all rescue incidents and rescue teams.
// synchronized means only one thread can use these methods at a time, so the data stays correct.

public class IncidentManager {
    // keeps items in the exact order they were added
    private final Map<String, RescueIncident> incidents = new LinkedHashMap<>();
    private final Map<String, RescueTeam> teams = new LinkedHashMap<>();

    // Helper classes to calculate urgency and match the right teams
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();


    private int nextIdNumber = 1;

    // Team Management

    // Adds a new rescue team after checking that its ID isn't already taken
    public synchronized void registerTeam(RescueTeam team) throws InvalidTeamException {
        if (teams.containsKey(team.getTeamId())) {
            throw new InvalidTeamException("Team ID already exists: " + team.getTeamId());
        }
        teams.put(team.getTeamId(), team);
        AppLogger.info("Team registered: " + team.getTeamId());
    }

    // Returns a copy of all registered teams as a List
    public synchronized List<RescueTeam> getAllTeams() {
        return new ArrayList<>(teams.values());
    }

    // Finds a specific team by ID, or throws an error if it doesn't exist
    public synchronized RescueTeam getTeam(String teamId) throws RescueException {
        RescueTeam team = teams.get(teamId);
        if (team == null) {
            throw new RescueException("Team not found: " + teamId);
        }
        return team;
    }

    // Incident Management

    // Creates a formatted ID like INC001, INC002, and increments the counter
    public synchronized String generateIncidentId() {
        return String.format("INC%03d", nextIdNumber++);
    }

    // Saves an incident to memory and makes sure the ID counter stays ahead of it
    public synchronized void addIncident(RescueIncident incident) throws DuplicateIncidentException {
        if (incidents.containsKey(incident.getIncidentId())) {
            throw new DuplicateIncidentException("Duplicate incident ID: " + incident.getIncidentId());
        }
        incidents.put(incident.getIncidentId(), incident);
        updateCounter(incident.getIncidentId());
    }

    // Main workflow for a brand new incident
    public synchronized void reportIncident(RescueIncident incident) throws RescueException {
        calculator.assess(incident);
        incident.setStatus(IncidentStatus.PENDING_ASSIGNMENT);
        addIncident(incident);
        AppLogger.info("Incident reported: " + incident.getIncidentId() + " priority="
                + incident.getPriorityLevel() + " status=" + incident.getStatus());
    }

    // Re links busy teams when loading saved data from a file on startup
    public synchronized void restoreAssignment(RescueIncident incident) {
        if (incident.getStatus() == IncidentStatus.ASSIGNED
                || incident.getStatus() == IncidentStatus.IN_PROGRESS) {
            RescueTeam team = teams.get(incident.getAssignedTeamId());
            if (team != null) {
                team.assignIncident(); // Marks the team as busy
            }
        }
    }

    // Finds a specific incident by ID, or throws an error if it doesn't exist
    public synchronized RescueIncident getIncident(String incidentId) throws RescueException {
        RescueIncident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new RescueException("Incident not found: " + incidentId);
        }
        return incident;
    }

    // Searches for qualified teams for an incident
    public synchronized List<RescueTeam> findSuitableTeams(String incidentId) throws RescueException {
        RescueIncident incident = getIncident(incidentId);
        return matcher.findSuitableTeams(incident, getAllTeams());
    }

    // Validates all rules and assigns a rescue team to an incident
    public synchronized void assignTeam(String incidentId, String teamId) throws RescueException {
        RescueIncident incident = getIncident(incidentId);

        // Only pending incidents can be assigned
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new RescueException("Incident " + incidentId + " is already " + incident.getStatus());
        }
        RescueTeam team = getTeam(teamId);

        // Check the team is available
        if (!team.isAvailable()) {
            throw new TeamUnavailableException("Team " + teamId + " is not available");
        }
        // Check animal type and skill
        if (!team.canHandle(incident.getAnimal().getType())) {
            throw new InvalidTeamException("Team " + teamId + " cannot handle " + incident.getAnimal().getType());
        }
        String skill = incident.getAnimal().getRequiredSkill();
        if (!team.hasSkill(skill)) {
            throw new InvalidTeamException("Team " + teamId + " does not have the skill: " + skill);
        }
        // Check equipment
        if (!team.hasAllEquipment(incident.getRequiredEquipment())) {
            throw new MissingEquipmentException("Team " + teamId + " does not have the required equipment: "
                    + incident.getRequiredEquipment());
        }

        // Update both the team and the incident
        team.assignIncident();
        incident.setAssignedTeamId(teamId);
        incident.setStatus(IncidentStatus.ASSIGNED);

        AppLogger.info("Team " + teamId + " assigned to incident " + incidentId);
    }

    // Updates the status of an assigned incident
    public synchronized void updateStatus(String incidentId, IncidentStatus newStatus) throws RescueException {
        RescueIncident incident = getIncident(incidentId);

        if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
            throw new RescueException("A team must be assigned to " + incidentId + " first");
        }
        if (incident.getStatus() == IncidentStatus.COMPLETED) {
            throw new RescueException("Incident " + incidentId + " is already completed");
        }
        if (newStatus != IncidentStatus.IN_PROGRESS && newStatus != IncidentStatus.COMPLETED) {
            throw new RescueException("New status must be IN_PROGRESS or COMPLETED");
        }

        RescueTeam team = null;
        if (newStatus == IncidentStatus.COMPLETED) {
            team = getTeam(incident.getAssignedTeamId());
        }
        incident.setStatus(newStatus);
        if (team != null) {
            team.completeIncident(); // Frees up the team
        }
        AppLogger.info("Incident " + incidentId + " is now " + newStatus);
    }

    public synchronized void completeIncident(String incidentId) throws RescueException {
        updateStatus(incidentId, IncidentStatus.COMPLETED);
    }

    // Filtered Lists for UI and Reports

    // Returns the incidents assigned to one team
    public synchronized List<RescueIncident> getIncidentsForTeam(String teamId) throws RescueException {
        getTeam(teamId); // Checks that the team exists
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident i : getAllIncidents()) {
            if (teamId.equals(i.getAssignedTeamId())) {
                list.add(i);
            }
        }
        return list;
    }

    // Returns all incidents sorted by priority
    public synchronized List<RescueIncident> getAllIncidents() {
        List<RescueIncident> list = new ArrayList<>(incidents.values());
        Collections.sort(list);
        return list;
    }

    // Returns only incidents that are completely finished
    public synchronized List<RescueIncident> getCompletedIncidents() {
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident i : getAllIncidents()) {
            if (i.getStatus() == IncidentStatus.COMPLETED) list.add(i);
        }
        return list;
    }

    // Returns all active or open incidents (everything except COMPLETED)
    public synchronized List<RescueIncident> getPendingIncidents() {
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident i : getAllIncidents()) {
            if (i.getStatus() != IncidentStatus.COMPLETED) list.add(i);
        }
        return list;
    }

    // Returns incidents that still need a team assigned to them
    public synchronized List<RescueIncident> getUnassignedIncidents() {
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident i : getAllIncidents()) {
            if (i.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                list.add(i);
            }
        }
        return list;
    }

    // Helper Methods

    // Extracts the number from an ID (e.g., "005" from "INC005") and updates nextIdNumber
    // so newly generated IDs never collide with existing ones loaded from files
    private void updateCounter(String id) {
        if (id.startsWith("INC")) {
            try {
                int number = Integer.parseInt(id.substring(3)); // Strips "INC" and parses the digits
                if (number >= nextIdNumber) {
                    nextIdNumber = number + 1;
                }
            } catch (NumberFormatException e) {
                // Ignore if the ID doesn't follow the standard "INC###" number format
            }
        }
    }
}