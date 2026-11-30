package util;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

// Writes important events to logs/rescue.log
public class AppLogger {
    private static final Logger LOGGER = Logger.getLogger("RescueSystem");

    // This block runs once, when the class is first used
    static {
        LOGGER.setUseParentHandlers(false);   // do not print logs on the console
        try {
            new File("logs").mkdirs();
            FileHandler handler = new FileHandler("logs/rescue.log", true);  // true = append
            handler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(handler);
        } catch (IOException | SecurityException e) {
            System.err.println("Warning: could not create the log file: " + e.getMessage());
        }
    }

    public static void info(String message) {
        LOGGER.info(message);
    }

    public static void warning(String message) {
        LOGGER.warning(message);
    }

    public static void error(String message) {
        LOGGER.severe(message);
    }
}