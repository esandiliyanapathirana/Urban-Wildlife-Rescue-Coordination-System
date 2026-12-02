package tests;

import enums.*;
import ExceptionClasses.RescueException;
import model.*;

import java.util.List;

//Small helper methods that create sample teams and incidents for the tests.
public class TestHelper {

    public static RescueTeam birdTeam(String id, TeamStatus status, int max) throws RescueException {
        return new RescueTeam(id, List.of("Member"), List.of(AnimalType.BIRD), List.of("bird handling"),
                List.of(new Equipment("animal carrier")), status, max);
    }

    public static RescueTeam birdTeamWithClimbing(String id) throws RescueException {
        return new RescueTeam(id, List.of("Member"), List.of(AnimalType.BIRD), List.of("bird handling"),
                List.of(new Equipment("animal carrier"), new Equipment("climbing equipment")),
                TeamStatus.AVAILABLE, 2);
    }

    public static RescueIncident birdIncident(String id, AnimalCondition condition, String location,
                                              int count, boolean danger, List<Equipment> needs) throws RescueException {
        return new RescueIncident(id, AnimalFactory.create("bird", "Crow"), condition, location,
                count, danger, needs, "0770000000");
    }

    public static RescueIncident simpleBirdIncident(String id) throws RescueException {
        return birdIncident(id, AnimalCondition.INJURED, "Park", 1, false, List.of());
    }
}
