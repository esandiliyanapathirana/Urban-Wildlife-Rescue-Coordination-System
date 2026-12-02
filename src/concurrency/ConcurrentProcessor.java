package concurrency;

import enums.AnimalCondition;
import ExceptionClasses.RescueException;
import model.AnimalFactory;
import model.RescueIncident;
import model.RescueTeam;
import service.IncidentManager;
import service.PriorityCalculator;
import util.AppLogger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;


//Demonstrates concurrent processing with a pool of worker threads as processing many reports,calculating priorities and searching teams for pending incidents.

public class ConcurrentProcessor {
    private static final int THREAD_COUNT = 3;

    private final IncidentManager manager;
    private final PriorityCalculator calculator = new PriorityCalculator();

    public ConcurrentProcessor(IncidentManager manager) {
        this.manager = manager;
    }

    // Process multiple incoming rescue reports at the same time
    public void processReports(List<RescueIncident> reports) {
        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
        for (RescueIncident incident : reports) {
            pool.submit(() -> {
                try {
                    manager.reportIncident(incident);
                    System.out.println("  [" + Thread.currentThread().getName() + "] processed report "
                            + incident.getIncidentId());
                } catch (RescueException e) {
                    System.out.println("  [" + Thread.currentThread().getName() + "] error: " + e.getMessage());
                }
            });
        }
        finish(pool);
    }

    // Calculate the priority of many incidents at the same time
    public void calculatePriorities(List<RescueIncident> incidents) {
        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
        for (RescueIncident incident : incidents) {
            pool.submit(() -> {
                try {
                    calculator.assess(incident);
                    System.out.println("  [" + Thread.currentThread().getName() + "] " + incident.getIncidentId()
                            + " -> " + incident.getPriorityLevel() + " (" + incident.getPriorityScore() + ")");
                } catch (RescueException e) {
                    System.out.println("  [" + Thread.currentThread().getName() + "] error: " + e.getMessage());
                }
            });
        }
        finish(pool);
    }

    //Search for suitable teams for all waiting incidents at the same time
    public Map<String, List<RescueTeam>> searchTeamsForPendingIncidents() {
        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
        Map<String, Future<List<RescueTeam>>> futures = new LinkedHashMap<>();

        for (RescueIncident incident : manager.getUnassignedIncidents()) {
            String id = incident.getIncidentId();
            Callable<List<RescueTeam>> task = () -> manager.findSuitableTeams(id);
            futures.put(id, pool.submit(task));
        }

        Map<String, List<RescueTeam>> results = new LinkedHashMap<>();
        for (Map.Entry<String, Future<List<RescueTeam>>> entry : futures.entrySet()) {
            try {
                results.put(entry.getKey(), entry.getValue().get());   // waits for the result
            } catch (InterruptedException | ExecutionException e) {
                AppLogger.error("Team search failed for " + entry.getKey() + ": " + e.getMessage());
                results.put(entry.getKey(), new ArrayList<>());
            }
        }
        finish(pool);
        return results;
    }

    //Runs all three demonstrations with sample data (used by the menu).
    public void runDemo() {
        List<RescueIncident> samples = new ArrayList<>();
        try {
            samples.add(sample("bird", "Owl", AnimalCondition.INJURED, "Main Road, Kandy", 1, true));
            samples.add(sample("mammal", "Monkey", AnimalCondition.TRAPPED, "Roof of a shop, Galle", 2, false));
            samples.add(sample("reptile", "Cobra", AnimalCondition.DISPLACED, "Garden in Nugegoda", 1, true));
            samples.add(sample("bird", "Heron", AnimalCondition.ABANDONED, "Canal bank, Colombo 07", 3, false));
            samples.add(sample("mammal", "Squirrel", AnimalCondition.INJURED, "Park in Negombo", 1, false));
        } catch (RescueException e) {
            System.out.println("Could not create sample reports: " + e.getMessage());
            return;
        }

        System.out.println("\n(a) Processing " + samples.size() + " reports concurrently:");
        processReports(samples);

        System.out.println("\n(b) Recalculating priorities concurrently:");
        calculatePriorities(manager.getAllIncidents());

        System.out.println("\n(c) Searching teams for waiting incidents concurrently:");
        Map<String, List<RescueTeam>> results = searchTeamsForPendingIncidents();
        for (Map.Entry<String, List<RescueTeam>> entry : results.entrySet()) {
            List<String> ids = new ArrayList<>();
            for (RescueTeam team : entry.getValue()) {
                ids.add(team.getTeamId());
            }
            System.out.println("  " + entry.getKey() + " -> "
                    + (ids.isEmpty() ? "no suitable team (Pending Assignment)" : ids));
        }
    }

    private RescueIncident sample(String type, String species, AnimalCondition condition,
                                  String location, int count, boolean danger) throws RescueException {
        return new RescueIncident(manager.generateIncidentId(), AnimalFactory.create(type, species),
                condition, location, count, danger, new ArrayList<>(), "0770000000");
    }

    // Stop accepting new tasks and wait for the running ones to finish
    private void finish(ExecutorService pool) {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
