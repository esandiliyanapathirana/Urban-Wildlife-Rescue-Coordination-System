package model;

import ExceptionClasses.RescueException;
import service.IncidentManager;

//The staff member who reviews incidents and assigns teams.
public class RescueCoordinator {
    private final String coordinatorId;
    private final String name;

    public RescueCoordinator(String coordinatorId, String name) {
        this.coordinatorId = coordinatorId;
        this.name = name;
    }

    public void assignTeam(IncidentManager manager, String incidentId, String teamId) throws RescueException {
        manager.assignTeam(incidentId, teamId);
        System.out.println("Coordinator " + name + " assigned " + teamId + " to " + incidentId);
    }

    public String getCoordinatorId() { return coordinatorId; }
    public String getName() { return name; }
}
