import concurrency.ConcurrentProcessor;
import ExceptionClasses.FileOperationException;
import io.FileManager;
import service.IncidentManager;

// Tests the concurrency classes
public class Main {
    public static void main(String[] args) {
        IncidentManager manager = new IncidentManager();
        FileManager fileManager = new FileManager();

        try {
            fileManager.loadTeams("data/teams.csv", manager);
            fileManager.loadIncidents("data/incidents.csv", manager);
        } catch (FileOperationException e) {
            System.out.println("File error: " + e.getMessage());
            return;
        }

        new ConcurrentProcessor(manager).runDemo();
        System.out.println("\nTotal incidents now: " + manager.getAllIncidents().size());
    }
}
