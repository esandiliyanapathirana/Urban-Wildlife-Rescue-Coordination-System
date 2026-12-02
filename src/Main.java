import io.FileManager;
import model.RescueCoordinator;
import service.IncidentManager;
import ui.ConsoleMenu;

// Starts the Urban Wildlife Rescue Coordination System
public class Main {
    public static void main(String[] args) {
        // Set up the core services for incidents, file storage, and team assignment
        IncidentManager manager = new IncidentManager();
        FileManager fileManager = new FileManager();
        RescueCoordinator coordinator = new RescueCoordinator("C01", "Coordinator");

        // Launch the console menu to interact with the user
        new ConsoleMenu(manager, fileManager, coordinator).start();
    }
}