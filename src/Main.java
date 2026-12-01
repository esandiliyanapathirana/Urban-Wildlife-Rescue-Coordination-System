import enums.AnimalCondition;
import enums.AnimalType;
import enums.TeamStatus;
import ExceptionClasses.RescueException;
import model.*;
import service.IncidentManager;

import java.util.List;


public class Main {
    public static void main(String[] args) {
        IncidentManager manager = new IncidentManager();
        RescueCoordinator coordinator = new RescueCoordinator("C01", "Esandi");

        try {
            // ----- teams -----
            manager.registerTeam(new RescueTeam("T01", List.of("Nimal", "Kasun"),
                    List.of(AnimalType.BIRD), List.of("bird handling"),
                    List.of(new Equipment("animal carrier"), new Equipment("climbing equipment")),
                    TeamStatus.AVAILABLE, 2));
            manager.registerTeam(new RescueTeam("T02", List.of("Sunil", "Amali"),
                    List.of(AnimalType.MAMMAL), List.of("mammal handling"),
                    List.of(new Equipment("animal carrier")),
                    TeamStatus.AVAILABLE, 1));
            manager.registerTeam(new RescueTeam("T03", List.of("Ruwan"),
                    List.of(AnimalType.BIRD), List.of("bird handling"),
                    List.of(new Equipment("animal carrier")),
                    TeamStatus.UNAVAILABLE, 1));

            // ----- incidents -----
            RescueIncident i1 = new RescueIncident(manager.generateIncidentId(),
                    AnimalFactory.create("bird", "Crow"), AnimalCondition.INJURED, "Galle Road, Colombo 03",
                    1, true, List.of(new Equipment("climbing equipment")), "0771234567");
            RescueIncident i2 = new RescueIncident(manager.generateIncidentId(),
                    AnimalFactory.create("reptile", "Python"), AnimalCondition.TRAPPED, "Drain near Kandy Lake",
                    1, false, List.of(new Equipment("snake hook")), "0712345678");
            RescueIncident i3 = new RescueIncident(manager.generateIncidentId(),
                    AnimalFactory.create("bird", "Pigeon"), AnimalCondition.DISPLACED, "Viharamahadevi Park",
                    2, false, List.of(), "0701112222");

            manager.reportIncident(i1);
            manager.reportIncident(i2);
            manager.reportIncident(i3);

            System.out.println("=== Incidents (sorted by priority) ===");
            for (RescueIncident i : manager.getAllIncidents()) {
                System.out.println(i);
            }

            System.out.println("\n=== Suitable teams for " + i1.getIncidentId() + " ===");
            for (RescueTeam t : manager.findSuitableTeams(i1.getIncidentId())) {
                System.out.println(t);
            }

            System.out.println("\n=== Assigning ===");
            coordinator.assignTeam(manager, i1.getIncidentId(), "T01");

            // ----- error cases -----
            System.out.println("\n=== Error cases ===");
            try {
                manager.assignTeam(i3.getIncidentId(), "T03");     // unavailable team
            } catch (RescueException e) {
                System.out.println("Error: " + e.getMessage());
            }
            try {
                manager.assignTeam(i3.getIncidentId(), "T02");     // team cannot handle birds
            } catch (RescueException e) {
                System.out.println("Error: " + e.getMessage());
            }
            try {
                manager.reportIncident(i1);                        // duplicate ID
            } catch (RescueException e) {
                System.out.println("Error: " + e.getMessage());
            }
            try {
                new RescueIncident("INC999", AnimalFactory.create("fish", "Koi"), AnimalCondition.INJURED,
                        "Lake", 1, false, List.of(), "0700000000");  // invalid animal type
            } catch (RescueException e) {
                System.out.println("Error: " + e.getMessage());
            }

            System.out.println("\n=== Pending incidents ===");
            for (RescueIncident i : manager.getPendingIncidents()) {
                System.out.println(i);
            }
        } catch (RescueException e) {
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }
}