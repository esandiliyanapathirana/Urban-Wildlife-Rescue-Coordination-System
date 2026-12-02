package tests;

import concurrency.ConcurrentProcessor;
import enums.TeamStatus;
import ExceptionClasses.RescueException;
import model.RescueIncident;
import org.junit.jupiter.api.Test;
import service.IncidentManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyTest {

    @Test
    void manyReportsProcessedConcurrentlyAreAllStored() throws RescueException {
        IncidentManager manager = new IncidentManager();
        List<RescueIncident> reports = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            reports.add(TestHelper.simpleBirdIncident(manager.generateIncidentId()));
        }
        new ConcurrentProcessor(manager).processReports(reports);
        assertEquals(100, manager.getAllIncidents().size());
    }

    @Test
    void generatedIdsAreUniqueAcrossThreads() throws Exception {
        IncidentManager manager = new IncidentManager();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<String>> futures = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            futures.add(pool.submit(manager::generateIncidentId));
        }
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Future<String> f : futures) {
            ids.add(f.get());
        }
        pool.shutdown();
        assertEquals(200, ids.size());
    }

    @Test
    void teamIsNeverAssignedBeyondItsMaximumWorkload() throws Exception {
        IncidentManager manager = new IncidentManager();
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 2));   // max 2 at a time
        for (int i = 1; i <= 10; i++) {
            manager.reportIncident(TestHelper.simpleBirdIncident("INC" + i));
        }

        ExecutorService pool = Executors.newFixedThreadPool(10);
        AtomicInteger successes = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            String id = "INC" + i;
            futures.add(pool.submit(() -> {
                try {
                    manager.assignTeam(id, "T1");
                    successes.incrementAndGet();
                } catch (RescueException e) {
                    // expected for the incidents that arrive after the team is full
                }
            }));
        }
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertEquals(2, successes.get());
        assertEquals(2, manager.getTeam("T1").getCurrentIncidents());
    }

    @Test
    void concurrentTeamSearchReturnsResultForEveryWaitingIncident() throws RescueException {
        IncidentManager manager = new IncidentManager();
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 5));
        for (int i = 1; i <= 6; i++) {
            manager.reportIncident(TestHelper.simpleBirdIncident("INC" + i));
        }
        var results = new ConcurrentProcessor(manager).searchTeamsForPendingIncidents();
        assertEquals(6, results.size());
        for (List<model.RescueTeam> teams : results.values()) {
            assertEquals(1, teams.size());
        }
    }
}
