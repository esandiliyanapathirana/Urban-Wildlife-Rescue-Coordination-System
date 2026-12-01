package io;

import enums.*;
import ExceptionClasses.*;
import model.*;
import service.IncidentManager;
import util.AppLogger;

import java.io.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


//Handles reading or writing CSV files and generating summary reports.

public class FileManager {
    private static final String TEAM_HEADER =
            "teamId,members,animalCategories,skills,equipment,status,maxIncidents";
    private static final String INCIDENT_HEADER =
            "incidentId,animalType,species,condition,location,animalCount,immediateDanger,"
                    + "requiredEquipment,reporterContact,priorityScore,priorityLevel,status,assignedTeamId";

    // Stores error messages for corrupted rows that were skipped during file loading
    private final List<String> warnings = new ArrayList<>();

    public List<String> getWarnings() {
        return new ArrayList<>(warnings);
    }


    //  Loading Data from CSV
    // Reads teams from a CSV file. Skips invalid rows and logs them as warnings.
    public int loadTeams(String path, IncidentManager manager) throws FileOperationException {
        warnings.clear();
        int loaded = 0;
        // try with resources automatically closes the file reader when finished
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            reader.readLine(); // Skip the top column header row
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue; // Ignore empty lines
                }
                try {
                    manager.registerTeam(parseTeam(line));
                    loaded++;
                } catch (RescueException e) {
                    // Catch row specific errors so one bad line doesn't crash the whole import
                    addWarning(path, lineNumber, e.getMessage());
                }
            }
        } catch (IOException e) {
            AppLogger.error("Cannot read " + path + ": " + e.getMessage());
            throw new FileOperationException("Cannot read file " + path);
        }
        AppLogger.info("Loaded " + loaded + " teams from " + path);
        return loaded;
    }

    // Reads incidents from a CSV file (Teams must be loaded first so assignments link properly)
    public int loadIncidents(String path, IncidentManager manager) throws FileOperationException {
        warnings.clear();
        int loaded = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            reader.readLine(); // Skip the top column header row
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    RescueIncident incident = parseIncident(line);
                    manager.addIncident(incident);
                    manager.restoreAssignment(incident); // Re links busy teams if status is ASSIGNED
                    loaded++;
                } catch (RescueException e) {
                    addWarning(path, lineNumber, e.getMessage());
                }
            }
        } catch (IOException e) {
            AppLogger.error("Cannot read " + path + ": " + e.getMessage());
            throw new FileOperationException("Cannot read file " + path);
        }
        AppLogger.info("Loaded " + loaded + " incidents from " + path);
        return loaded;
    }

    // Converts a single CSV line into a RescueTeam object
    private RescueTeam parseTeam(String line) throws RescueException {
        // "-1" ensures trailing empty columns (like an empty equipment list) aren't dropped
        String[] p = line.split(",", -1);
        if (p.length != 7) {
            throw new InvalidCsvDataException("Expected 7 columns but found " + p.length);
        }

        // Convert semicolon-separated animal type strings into AnimalType enums
        List<AnimalType> categories = new ArrayList<>();
        for (String text : splitList(p[2])) {
            categories.add(AnimalType.fromString(text));
        }

        return new RescueTeam(p[0].trim(), splitList(p[1]), categories, splitList(p[3]),
                toEquipmentList(splitList(p[4])), TeamStatus.fromString(p[5]), parseInt(p[6]));
    }

    // Converts a single CSV line into a RescueIncident object
    private RescueIncident parseIncident(String line) throws RescueException {
        String[] p = line.split(",", -1);
        if (p.length != 13) {
            throw new InvalidCsvDataException("Expected 13 columns but found " + p.length);
        }

        Animal animal = AnimalFactory.create(p[1], fromCsv(p[2]));
        RescueIncident incident = new RescueIncident(p[0].trim(), animal, AnimalCondition.fromString(p[3]),
                fromCsv(p[4]), parseInt(p[5]), parseBoolean(p[6]), toEquipmentList(splitList(p[7])), fromCsv(p[8]));

        // Restore saved priority, status, and assigned team ID
        incident.setPriority(parseInt(p[9]), PriorityLevel.fromString(p[10]));
        incident.setStatus(IncidentStatus.fromString(p[11]));
        incident.setAssignedTeamId(p[12].trim());
        return incident;
    }


    //  Saving Data and Generating Reports
    // Exports all current incidents to a CSV file
    public void saveIncidents(String path, IncidentManager manager) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : manager.getAllIncidents()) {
            lines.add(String.join(",",
                    i.getIncidentId(),
                    i.getAnimal().getType().name(),
                    toCsv(i.getAnimal().getSpecies()),
                    i.getCondition().name(),
                    toCsv(i.getLocation()),
                    String.valueOf(i.getAnimalCount()),
                    String.valueOf(i.isImmediateDanger()),
                    joinEquipment(i.getRequiredEquipment()),
                    toCsv(i.getReporterContact()),
                    String.valueOf(i.getPriorityScore()),
                    i.getPriorityLevel().name(),
                    i.getStatus().name(),
                    i.getAssignedTeamId()));
        }
        writeLines(path, lines);
        AppLogger.info("Saved " + (lines.size() - 1) + " incidents to " + path);
    }

    // Exports all registered rescue teams to a CSV file
    public void saveTeams(String path, IncidentManager manager) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam t : manager.getAllTeams()) {
            List<String> categories = new ArrayList<>();
            for (AnimalType type : t.getAnimalCategories()) {
                categories.add(type.name());
            }
            lines.add(String.join(",",
                    t.getTeamId(),
                    toCsv(String.join(";", t.getMembers())),
                    String.join(";", categories),
                    toCsv(String.join(";", t.getSkills())),
                    joinEquipment(t.getEquipment()),
                    t.getStatus().name(),
                    String.valueOf(t.getMaxIncidents())));
        }
        writeLines(path, lines);
        AppLogger.info("Saved " + (lines.size() - 1) + " teams to " + path);
    }

    // Creates a summary report of completed vs. pending rescues
    public void generateReport(String path, IncidentManager manager) throws FileOperationException {
        List<RescueIncident> completed = manager.getCompletedIncidents();
        List<RescueIncident> pending = manager.getPendingIncidents();

        List<String> lines = new ArrayList<>();
        lines.add("URBAN WILDLIFE RESCUE REPORT");
        lines.add("Generated: " + LocalDateTime.now());
        lines.add("");
        lines.add("COMPLETED INCIDENTS (" + completed.size() + ")");
        for (RescueIncident i : completed) {
            lines.add("  " + i);
        }
        lines.add("");
        lines.add("PENDING INCIDENTS (" + pending.size() + ")");
        for (RescueIncident i : pending) {
            lines.add("  " + i);
        }
        writeLines(path, lines);
        AppLogger.info("Report generated: " + path);
    }

    // Helper that creates missing parent directories and writes a list of strings to a file
    private void writeLines(String path, List<String> lines) throws FileOperationException {
        File file = new File(path);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs(); // Auto-create folders if they don't exist yet
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            AppLogger.error("Cannot write " + path + ": " + e.getMessage());
            throw new FileOperationException("Cannot write file " + path);
        }
    }

    //  Data Conversion and Parsing Helpers

    private void addWarning(String path, int lineNumber, String message) {
        String text = "Skipped line " + lineNumber + " of " + path + ": " + message;
        warnings.add(text);
        AppLogger.warning(text);
    }

    // Splits a semicolon-separated string (e.g., "Net;Gloves") into a clean List of strings
    private List<String> splitList(String text) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        for (String part : text.split(";")) {
            if (!part.isBlank()) {
                result.add(fromCsv(part.trim()));
            }
        }
        return result;
    }

    // Wraps a list of equipment name strings into actual Equipment objects
    private List<Equipment> toEquipmentList(List<String> names) {
        List<Equipment> list = new ArrayList<>();
        for (String name : names) {
            list.add(new Equipment(name));
        }
        return list;
    }

    // Converts a list of Equipment objects into a single semicolon-separated string for CSV export
    private String joinEquipment(List<Equipment> list) {
        List<String> names = new ArrayList<>();
        for (Equipment e : list) {
            names.add(toCsv(e.getName()));
        }
        return String.join(";", names);
    }

    // Safely parses an integer and throws a custom CSV exception if the text isn't a number
    private int parseInt(String text) throws InvalidCsvDataException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidCsvDataException("Not a valid number: '" + text + "'");
        }
    }

    // Strictly parses "true" or "false" (throws an error for anything else, unlike Boolean.parseBoolean)
    private boolean parseBoolean(String text) throws InvalidCsvDataException {
        String value = text.trim().toLowerCase();
        if (value.equals("true")) return true;
        if (value.equals("false")) return false;
        throw new InvalidCsvDataException("Expected true or false but found '" + text + "'");
    }

    // Escapes commas as "|" before saving so they don't accidentally split into extra CSV columns
    private String toCsv(String text) {
        return text == null ? "" : text.replace(",", "|");
    }

    // Restores "|" back into normal commas when reading from the CSV
    private String fromCsv(String text) {
        return text == null ? "" : text.replace("|", ",").trim();
    }
}