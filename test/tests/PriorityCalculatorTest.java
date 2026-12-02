package tests;

import enums.AnimalCondition;
import enums.PriorityLevel;
import ExceptionClasses.RescueException;
import model.RescueIncident;
import org.junit.jupiter.api.Test;
import service.PriorityCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PriorityCalculatorTest {
    private final PriorityCalculator calculator = new PriorityCalculator();

    @Test
    void injuredBirdInDangerOnRoadIsCritical() throws RescueException {
        RescueIncident i = TestHelper.birdIncident("I1", AnimalCondition.INJURED, "Galle Road", 1, true, List.of());
        calculator.assess(i);
        assertEquals(79, i.getPriorityScore());      // 30 + 30 + 4 + 15
        assertEquals(PriorityLevel.CRITICAL, i.getPriorityLevel());
    }

    @Test
    void displacedBirdInQuietPlaceIsLow() throws RescueException {
        RescueIncident i = TestHelper.birdIncident("I2", AnimalCondition.DISPLACED, "Garden", 1, false, List.of());
        calculator.assess(i);
        assertEquals(19, i.getPriorityScore());      // 10 + 0 + 4 + 5
        assertEquals(PriorityLevel.LOW, i.getPriorityLevel());
    }

    @Test
    void classifyUsesCorrectBoundaries() {
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(70));
        assertEquals(PriorityLevel.HIGH, calculator.classify(69));
        assertEquals(PriorityLevel.HIGH, calculator.classify(50));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(49));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(30));
        assertEquals(PriorityLevel.LOW, calculator.classify(29));
    }

    @Test
    void moreAnimalsGiveHigherScoreButCappedAtFive() throws RescueException {
        RescueIncident two = TestHelper.birdIncident("I3", AnimalCondition.TRAPPED, "Garden", 2, false, List.of());
        RescueIncident ten = TestHelper.birdIncident("I4", AnimalCondition.TRAPPED, "Garden", 10, false, List.of());
        RescueIncident five = TestHelper.birdIncident("I5", AnimalCondition.TRAPPED, "Garden", 5, false, List.of());
        assertTrue(calculator.calculateScore(five) > calculator.calculateScore(two));
        assertEquals(calculator.calculateScore(five), calculator.calculateScore(ten));
    }

    @Test
    void criticalIncidentsAreSortedBeforeLowOnes() throws RescueException {
        RescueIncident low = TestHelper.birdIncident("L", AnimalCondition.DISPLACED, "Garden", 1, false, List.of());
        RescueIncident critical = TestHelper.birdIncident("C", AnimalCondition.INJURED, "Main Road", 1, true, List.of());
        calculator.assess(low);
        calculator.assess(critical);
        List<RescueIncident> list = new ArrayList<>(List.of(low, critical));
        Collections.sort(list);
        assertEquals("C", list.get(0).getIncidentId());
    }
}
