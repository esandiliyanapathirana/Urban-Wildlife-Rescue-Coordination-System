package tests;

import enums.*;
import ExceptionClasses.*;
import model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.IncidentManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentManagerTest {
    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager();
    }

    @Test
    void generatedIdsAreUnique() {
        assertNotEquals(manager.generateIncidentId(), manager.generateIncidentId());
    }

    @Test
    void reportWithNoSuitableTeamIsPendingAssignment() throws RescueException {
        RescueIncident i = TestHelper.simpleBirdIncident("INC001");
        manager.reportIncident(i);
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, i.getStatus());
    }

    @Test
    void reportWithSuitableTeamStaysReportedAndGetsPriority() throws RescueException {
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 1));
        RescueIncident i = TestHelper.birdIncident("INC001", AnimalCondition.INJURED, "Main Road", 1, true, List.of());
        manager.reportIncident(i);
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, i.getStatus());
        assertEquals(PriorityLevel.CRITICAL, i.getPriorityLevel());
    }

    @Test
    void assignTeamWorks() throws RescueException {
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 1));
        manager.reportIncident(TestHelper.simpleBirdIncident("INC001"));
        manager.assignTeam("INC001", "T1");
        assertEquals(IncidentStatus.ASSIGNED, manager.getIncident("INC001").getStatus());
        assertEquals("T1", manager.getIncident("INC001").getAssignedTeamId());
        assertEquals(1, manager.getTeam("T1").getCurrentIncidents());
    }

    @Test
    void assigningUnavailableTeamThrowsException() throws RescueException {
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.UNAVAILABLE, 1));
        manager.reportIncident(TestHelper.simpleBirdIncident("INC001"));
        assertThrows(TeamUnavailableException.class, () -> manager.assignTeam("INC001", "T1"));
    }

    @Test
    void assigningTeamWithoutRequiredEquipmentThrowsException() throws RescueException {
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 1));   // has no climbing equipment
        RescueIncident i = TestHelper.birdIncident("INC001", AnimalCondition.INJURED, "Tree", 1, false,
                List.of(new Equipment("climbing equipment")));
        manager.reportIncident(i);
        assertThrows(MissingEquipmentException.class, () -> manager.assignTeam("INC001", "T1"));
    }

    @Test
    void duplicateIncidentIdIsRejected() throws RescueException {
        manager.reportIncident(TestHelper.simpleBirdIncident("INC001"));
        assertThrows(DuplicateIncidentException.class,
                () -> manager.reportIncident(TestHelper.simpleBirdIncident("INC001")));
    }

    @Test
    void duplicateTeamIdIsRejected() throws RescueException {
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 1));
        assertThrows(InvalidTeamException.class,
                () -> manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 1)));
    }

    @Test
    void completingIncidentFreesTheTeam() throws RescueException {
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 1));
        manager.reportIncident(TestHelper.simpleBirdIncident("INC001"));
        manager.assignTeam("INC001", "T1");
        manager.completeIncident("INC001");
        assertEquals(IncidentStatus.COMPLETED, manager.getIncident("INC001").getStatus());
        assertEquals(0, manager.getTeam("T1").getCurrentIncidents());
        assertEquals(TeamStatus.AVAILABLE, manager.getTeam("T1").getStatus());
    }

    @Test
    void teamAtMaximumWorkloadIsNotSuggested() throws RescueException {
        manager.registerTeam(TestHelper.birdTeam("T1", TeamStatus.AVAILABLE, 1));
        manager.reportIncident(TestHelper.simpleBirdIncident("INC001"));
        manager.reportIncident(TestHelper.simpleBirdIncident("INC002"));
        manager.assignTeam("INC001", "T1");
        assertTrue(manager.findSuitableTeams("INC002").isEmpty());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.getIncident("INC002").getStatus());
    }

    @Test
    void unknownIncidentThrowsException() {
        assertThrows(RescueException.class, () -> manager.getIncident("NOPE"));
    }

    @Test
    void invalidInputIsRejectedWhenCreatingObjects() {
        assertThrows(InvalidAnimalTypeException.class, () -> AnimalFactory.create("fish", "Koi"));
        assertThrows(MissingLocationException.class,
                () -> TestHelper.birdIncident("X", AnimalCondition.INJURED, " ", 1, false, List.of()));
        assertThrows(InvalidPriorityException.class,
                () -> TestHelper.birdIncident("X", AnimalCondition.INJURED, "Park", 0, false, List.of()));
        assertThrows(InvalidPriorityException.class, () -> AnimalCondition.fromString("sleepy"));
        assertThrows(InvalidTeamException.class,
                () -> new RescueTeam("", List.of("A"), List.of(AnimalType.BIRD), List.of(), List.of(),
                        TeamStatus.AVAILABLE, 1));
    }
}
