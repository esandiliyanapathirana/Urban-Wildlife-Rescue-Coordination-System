package tests;

import enums.TeamStatus;
import ExceptionClasses.FileOperationException;
import ExceptionClasses.RescueException;
import io.FileManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import service.IncidentManager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileManagerTest {
    private final FileManager fileManager = new FileManager();

    @Test
    void saveAndReloadKeepsIncidentsAndTeams(@TempDir Path folder) throws RescueException {
        IncidentManager original = new IncidentManager();
        original.registerTeam(TestHelper.birdTeamWithClimbing("T1"));
        original.reportIncident(TestHelper.birdIncident("INC001", enums.AnimalCondition.INJURED,
                "Galle Road, Colombo 03", 1, true, List.of()));       // location contains a comma
        original.assignTeam("INC001", "T1");

        String teams = folder.resolve("teams.csv").toString();
        String incidents = folder.resolve("incidents.csv").toString();
        fileManager.saveTeams(teams, original);
        fileManager.saveIncidents(incidents, original);

        IncidentManager reloaded = new IncidentManager();
        assertEquals(1, fileManager.loadTeams(teams, reloaded));
        assertEquals(1, fileManager.loadIncidents(incidents, reloaded));

        assertEquals("Galle Road, Colombo 03", reloaded.getIncident("INC001").getLocation());
        assertEquals("T1", reloaded.getIncident("INC001").getAssignedTeamId());
        assertEquals(79, reloaded.getIncident("INC001").getPriorityScore());
        assertEquals(1, reloaded.getTeam("T1").getCurrentIncidents());   // workload restored
        assertEquals("INC002", reloaded.generateIncidentId());           // ID counter continues
    }

    @Test
    void invalidTeamRowsAreSkippedWithWarnings() throws FileOperationException {
        IncidentManager manager = new IncidentManager();
        int loaded = fileManager.loadTeams("data/invalid_teams.csv", manager);
        assertEquals(1, loaded);                                  // only the first row is valid
        assertEquals(4, fileManager.getWarnings().size());        // bad type, missing column, bad number, duplicate
    }

    @Test
    void invalidIncidentRowsAreSkippedWithWarnings() throws FileOperationException {
        IncidentManager manager = new IncidentManager();
        int loaded = fileManager.loadIncidents("data/invalid_incidents.csv", manager);
        assertEquals(1, loaded);
        assertEquals(5, fileManager.getWarnings().size());
    }

    @Test
    void missingFileThrowsFileOperationException() {
        assertThrows(FileOperationException.class,
                () -> fileManager.loadTeams("data/does_not_exist.csv", new IncidentManager()));
    }

    @Test
    void unwritableLocationThrowsFileOperationException(@TempDir Path folder) throws IOException {
        File blocker = folder.resolve("blocker").toFile();
        Files.writeString(blocker.toPath(), "I am a file, not a folder");
        String impossiblePath = blocker.getPath() + "/report.txt";      // a file cannot contain files
        assertThrows(FileOperationException.class,
                () -> fileManager.generateReport(impossiblePath, new IncidentManager()));
    }

    @Test
    void reportContainsCompletedAndPendingSections(@TempDir Path folder) throws Exception {
        IncidentManager manager = new IncidentManager();
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 2));
        manager.reportIncident(TestHelper.simpleBirdIncident("INC001"));
        manager.reportIncident(TestHelper.simpleBirdIncident("INC002"));
        manager.assignTeam("INC001", "T1");
        manager.completeIncident("INC001");

        Path report = folder.resolve("report.txt");
        fileManager.generateReport(report.toString(), manager);
        String text = Files.readString(report);
        assertTrue(text.contains("COMPLETED INCIDENTS (1)"));
        assertTrue(text.contains("PENDING INCIDENTS (1)"));
    }
}
