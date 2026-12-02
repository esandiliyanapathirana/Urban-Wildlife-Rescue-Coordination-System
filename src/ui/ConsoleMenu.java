package ui;

import concurrency.ConcurrentProcessor;
import enums.AnimalCondition;
import enums.AnimalType;
import enums.IncidentStatus;
import enums.TeamStatus;
import ExceptionClasses.FileOperationException;
import ExceptionClasses.InvalidContactException;
import ExceptionClasses.InvalidPriorityException;
import ExceptionClasses.MissingLocationException;
import ExceptionClasses.RescueException;
import io.FileManager;
import model.*;
import service.IncidentManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// Handles all user input and console output for the rescue system
public class ConsoleMenu {
    // File paths where teams, incidents, and reports are stored
    private static final String TEAMS_FILE = "data/teams.csv";
    private static final String INCIDENTS_FILE = "data/incidents.csv";
    private static final String REPORT_FILE = "data/rescue_report.txt";

    private final IncidentManager manager;
    private final FileManager fileManager;
    private final RescueCoordinator coordinator;
    private final ConcurrentProcessor processor;
    private final Scanner scanner = new Scanner(System.in);

    public ConsoleMenu(IncidentManager manager, FileManager fileManager, RescueCoordinator coordinator) {
        this.manager = manager;
        this.fileManager = fileManager;
        this.coordinator = coordinator;
        // Pass the same manager so changes from the concurrency demo show up here
        this.processor = new ConcurrentProcessor(manager);
    }

    // Loads saved data and keeps showing the menu until the user chooses 0
    public void start() {
        System.out.println("=== Urban Wildlife Rescue Coordination System ===");
        loadData();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");
            switch (choice) {
                case 1: reportIncident(); break;
                case 2: viewAllIncidents(); break;
                case 3: viewIncidentDetails(); break;
                case 4: registerTeam(); break;
                case 5: viewTeams(); break;
                case 6: viewAssignedIncidents(); break;
                case 7: assignTeam(); break;
                case 8: updateIncidentStatus(); break;
                case 9: generateReport(); break;
                case 10: runConcurrencyDemo(); break;
                case 0:
                    // Save everything before closing the program
                    saveAll();
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please enter a number from the menu.");
            }
        }
        System.out.println("Data saved. Goodbye!");
    }

    // Shows the main menu options on the screen
    private void printMenu() {
        System.out.println("\n----------- MAIN MENU -----------");
        System.out.println(" 1. Report incident");
        System.out.println(" 2. View all incidents (by priority)");
        System.out.println(" 3. View incident details");
        System.out.println(" 4. Register rescue team");
        System.out.println(" 5. View rescue teams");
        System.out.println(" 6. View incidents assigned to a team");
        System.out.println(" 7. Assign rescue team");
        System.out.println(" 8. Update incident status (in progress / completed)");
        System.out.println(" 9. Generate rescue report");
        System.out.println("10. Run concurrency demo");
        System.out.println(" 0. Save and exit");
    }

    // Menu actions

    // Asks the user for incident details and saves the new incident
    private void reportIncident() {
        System.out.println("\n--- Report New Incident ---");
        while (true) {
            String type = readText("Animal type (bird / reptile / mammal, or press Enter to cancel): ");
            if (type.isEmpty()) {
                System.out.println("Report cancelled. Nothing was saved.");
                return;
            }
            String species = readText("Species (e.g. crow, python): ");
            String condition = readText("Condition (injured / trapped / displaced / abandoned): ");
            String location = readText("Approximate location: ");
            int count = readInt("Number of animals: ");
            boolean danger = readYesNo("Immediate danger? (y/n): ");
            String equipment = readText("Special requirements, comma separated (press Enter for none): ");
            String contact = readText("Reporter contact details: ");

            try {
                Animal animal = AnimalFactory.create(type, species);
                AnimalCondition animalCondition = AnimalCondition.fromString(condition);

                // Validate before creating the ID
                if (location.isBlank()) {
                    throw new MissingLocationException("A location is required");
                }
                if (count < 1) {
                    throw new InvalidPriorityException("Number of animals must be at least 1");
                }
                if (contact.isBlank()) {
                    throw new InvalidContactException("Reporter contact details are required");
                }

                RescueIncident incident = new RescueIncident(manager.generateIncidentId(), animal, animalCondition,
                        location, count, danger, parseEquipment(equipment), contact);
                manager.reportIncident(incident);

                System.out.println("\nIncident reported. ID: " + incident.getIncidentId());
                System.out.println("Priority: " + incident.getPriorityLevel() + " (score " + incident.getPriorityScore() + ")");
                System.out.println("Status  : " + incident.getStatus());
                System.out.println("Advice  : " + animal.getHandlingAdvice());

                // Save right away so the new incident isn't lost if the app closes early
                saveIncidents();
                return;
            } catch (RescueException e) {
                System.out.println("Could not report the incident: " + e.getMessage());
                System.out.println("Please enter the details again.");
            }
        }
    }

    // Prints all incidents with the most urgent ones first
    private void viewAllIncidents() {
        List<RescueIncident> list = manager.getAllIncidents();
        if (list.isEmpty()) {
            System.out.println("There are no incidents.");
            return;
        }
        System.out.println("\n--- All incidents (Critical first) ---");
        for (RescueIncident incident : list) {
            System.out.println(incident);
        }
    }

    // Finds one incident by its ID and shows all its details
    private void viewIncidentDetails() {
        RescueIncident i = askForIncident("Error: ");
        if (i == null) {
            return;
        }
        System.out.println("\nIncident " + i.getIncidentId());
        System.out.println("  Animal            : " + i.getAnimal() + " x" + i.getAnimalCount());
        System.out.println("  Condition         : " + i.getCondition());
        System.out.println("  Location          : " + i.getLocation());
        System.out.println("  Immediate danger  : " + (i.isImmediateDanger() ? "Yes" : "No"));
        System.out.println("  Special needs     : " + i.getRequiredEquipment());
        System.out.println("  Reporter contact  : " + i.getReporterContact());
        System.out.println("  Priority          : " + i.getPriorityLevel() + " (score " + i.getPriorityScore() + ")");
        System.out.println("  Status            : " + i.getStatus());

        // Print "none" if no team has been assigned yet
        System.out.println("  Assigned team     : " + (i.getAssignedTeamId().isEmpty() ? "none" : i.getAssignedTeamId()));
        System.out.println("  Handling advice   : " + i.getAnimal().getHandlingAdvice());
    }

    // Asks for an incident ID until it exists, or returns null if the user presses Enter
    private RescueIncident askForIncident(String errorPrefix) {
        while (true) {
            String id = readText("Incident ID (or press Enter to cancel): ");
            if (id.isEmpty()) {
                System.out.println("Cancelled.");
                return null;
            }
            try {
                return manager.getIncident(id);
            } catch (RescueException e) {
                System.out.println(errorPrefix + e.getMessage());
            }
        }
    }

    // Asks for team details, registers the team, and saves it to the CSV file
    private void registerTeam() {
        System.out.println("\n--- Register Rescue Team ---");
        while (true) {
            String id = readText("Team ID (or press Enter to cancel): ");
            if (id.isEmpty()) {
                System.out.println("Registration cancelled. No team was saved.");
                return;
            }
            String members = readText("Team members (comma separated): ");
            String categories = readText("Animal categories (comma separated: bird, reptile, mammal): ");
            String skills = readText("Rescue skills (comma separated, e.g. bird handling): ");
            String equipment = readText("Available equipment (comma separated): ");
            String status = readText("Status (available / assigned / unavailable): ");
            int max = readInt("Maximum simultaneous incidents: ");

            try {
                // Convert each comma separated category name into an AnimalType enum
                List<AnimalType> types = new ArrayList<>();
                for (String text : splitByComma(categories)) {
                    types.add(AnimalType.fromString(text));
                }
                RescueTeam team = new RescueTeam(id, splitByComma(members), types, splitByComma(skills),
                        parseEquipment(equipment), TeamStatus.fromString(status), max);
                manager.registerTeam(team);
                System.out.println("Team " + team.getTeamId() + " registered.");
                saveTeams();
                return;
            } catch (RescueException e) {
                System.out.println("Could not register the team: " + e.getMessage());
                System.out.println("Please enter the details again.");
            }
        }
    }

    // Shows all registered rescue teams
    private void viewTeams() {
        List<RescueTeam> teams = manager.getAllTeams();
        if (teams.isEmpty()) {
            System.out.println("There are no rescue teams.");
            return;
        }
        System.out.println("\n--- Rescue teams ---");
        for (RescueTeam team : teams) {
            System.out.println(team);
        }
    }

    // Shows the incidents assigned to a team
    private void viewAssignedIncidents() {
        String teamId = readText("Team ID: ");
        try {
            List<RescueIncident> list = manager.getIncidentsForTeam(teamId);
            if (list.isEmpty()) {
                System.out.println("No assigned incidents were found for team " + teamId);
                return;
            }
            System.out.println("\n--- Incidents assigned to " + teamId + " ---");
            for (RescueIncident incident : list) {
                System.out.println(incident);
            }
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // Shows matching teams for an incident and assigns the team the user picks
    private void assignTeam() {
        RescueIncident incident = askForIncident("Could not assign the team: ");
        if (incident == null) {
            return;
        }
        String incidentId = incident.getIncidentId();
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            System.out.println("Cannot assign: incident " + incidentId + " is already " + incident.getStatus());
            return;
        }
        try {
            List<RescueTeam> suitable = manager.findSuitableTeams(incidentId);
            if (suitable.isEmpty()) {
                System.out.println("No suitable team is available. The incident stays PENDING_ASSIGNMENT.");
                return;
            }
            System.out.println("Suitable teams (lowest workload first):");
            for (RescueTeam team : suitable) {
                System.out.println("  " + team);
            }
        } catch (RescueException e) {
            System.out.println("Could not assign the team: " + e.getMessage());
            return;
        }

        // Ask for the team again if the one entered is refused
        while (true) {
            String teamId = readText("Enter the Team ID to assign (or press Enter to cancel): ");
            if (teamId.isEmpty()) {
                System.out.println("Nothing assigned. The incident stays PENDING_ASSIGNMENT.");
                return;
            }
            try {
                coordinator.assignTeam(manager, incidentId, teamId);
                // Save both files because assigning changes both the incident and the team's workload
                saveAll();
                return;
            } catch (RescueException e) {
                System.out.println("Could not assign the team: " + e.getMessage());
            }
        }
    }

    // Updates an incident's status and saves the data
    private void updateIncidentStatus() {
        while (true) {
            String id = readText("Incident ID (or press Enter to cancel): ");
            if (id.isEmpty()) {
                System.out.println("Update cancelled.");
                return;
            }
            String text = readText("New status (in_progress / completed): ");
            try {
                IncidentStatus newStatus = IncidentStatus.fromString(text);
                manager.updateStatus(id, newStatus);
                System.out.println("Incident " + id + " is now " + newStatus);
                saveAll();
                return;
            } catch (RescueException e) {
                System.out.println("Could not update the status: " + e.getMessage());
                if (cannotBeUpdated(id)) {
                    return;
                }
            }
        }
    }

    // True when the incident has no team yet or is already completed, so asking again would not help
    private boolean cannotBeUpdated(String id) {
        try {
            IncidentStatus status = manager.getIncident(id).getStatus();
            return status == IncidentStatus.PENDING_ASSIGNMENT || status == IncidentStatus.COMPLETED;
        } catch (RescueException e) {
            return false;
        }
    }

    // Creates a text summary report and shows how many incidents are done vs pending
    private void generateReport() {
        try {
            fileManager.generateReport(REPORT_FILE, manager);
            System.out.println("\n--- COMPLETED INCIDENTS (" + manager.getCompletedIncidents().size() + ") ---");
            for (RescueIncident i : manager.getCompletedIncidents()) {
                System.out.println(i);
            }
            System.out.println("\n--- PENDING INCIDENTS (" + manager.getPendingIncidents().size() + ") ---");
            for (RescueIncident i : manager.getPendingIncidents()) {
                System.out.println(i);
            }
            System.out.println("\nReport saved: " + REPORT_FILE);
        } catch (FileOperationException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // Runs the multi threaded worker demo and saves any updates made to incidents
    private void runConcurrencyDemo() {
        System.out.println("\n--- Concurrency demo (3 worker threads) ---");
        processor.runDemo();
        // Save any incident updates made by the worker threads
        saveIncidents();
    }

    // Loading and Saving

    // Loads teams and incidents from CSV files at startup (starts empty if files are missing)
    private void loadData() {
        try {
            int teams = fileManager.loadTeams(TEAMS_FILE, manager);
            System.out.println("Loaded " + teams + " teams.");
            printWarnings();
        } catch (FileOperationException e) {
            System.out.println("Warning: " + e.getMessage() + ". Starting with no teams.");
        }
        try {
            int incidents = fileManager.loadIncidents(INCIDENTS_FILE, manager);
            System.out.println("Loaded " + incidents + " incidents.");
            printWarnings();
        } catch (FileOperationException e) {
            System.out.println("Warning: " + e.getMessage() + ". Starting with no incidents.");
        }
    }

    // Shows any minor issues found while reading the CSV files
    private void printWarnings() {
        for (String warning : fileManager.getWarnings()) {
            System.out.println("  ! " + warning);
        }
    }

    // Writes current incidents to the CSV file
    private void saveIncidents() {
        try {
            fileManager.saveIncidents(INCIDENTS_FILE, manager);
        } catch (FileOperationException e) {
            System.out.println("Warning: could not save incidents. " + e.getMessage());
        }
    }

    // Writes current rescue teams to the CSV file
    private void saveTeams() {
        try {
            fileManager.saveTeams(TEAMS_FILE, manager);
        } catch (FileOperationException e) {
            System.out.println("Warning: could not save teams. " + e.getMessage());
        }
    }

    // Saves both incidents and teams
    private void saveAll() {
        saveIncidents();
        saveTeams();
    }

    // Helpers

    // Finds and prints suitable teams for an incident, ordered from least busy to busiest
    private void showSuitableTeams(String incidentId) throws RescueException {
        List<RescueTeam> suitable = manager.findSuitableTeams(incidentId);
        if (suitable.isEmpty()) {
            System.out.println("No suitable team is available. The incident stays in PENDING_ASSIGNMENT.");
        } else {
            System.out.println("Suitable teams (lowest workload first):");
            for (RescueTeam team : suitable) {
                System.out.println("  " + team);
            }
        }
    }

    // Turns comma separated equipment names into a list of Equipment objects
    private List<Equipment> parseEquipment(String text) {
        List<Equipment> list = new ArrayList<>();
        for (String name : splitByComma(text)) {
            list.add(new Equipment(name));
        }
        return list;
    }

    // Splits a comma separated string into a clean list without extra spaces or empty items
    private List<String> splitByComma(String text) {
        List<String> list = new ArrayList<>();
        if (text != null) {
            for (String part : text.split(",")) {
                if (!part.isBlank()) {
                    list.add(part.trim());
                }
            }
        }
        return list;
    }

    // Prints a prompt and returns the user's trimmed input
    private String readText(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    // Keeps asking until the user types a valid whole number
    private int readInt(String prompt) {
        while (true) {
            String text = readText(prompt);
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    // Keeps asking until the user enters y/yes or n/no
    private boolean readYesNo(String prompt) {
        while (true) {
            String text = readText(prompt).toLowerCase();
            if (text.equals("y") || text.equals("yes")) return true;
            if (text.equals("n") || text.equals("no")) return false;
            System.out.println("Please type y or n.");
        }
    }
}