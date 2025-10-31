package de.tuberlin.vs_12;

import java.util.logging.ConsoleHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class LoggingUtils {
    static {
        try {
            // Configure the root logger and handlers
            Logger rootLogger = Logger.getLogger("");
            rootLogger.setLevel(Configuration.getRootLogLevel()); // Set default level

            // Remove existing handlers to avoid duplicates
            for (java.util.logging.Handler handler : rootLogger.getHandlers()) {
                rootLogger.removeHandler(handler);
            }

            // Add console handler
            ConsoleHandler consoleHandler = new ConsoleHandler();
            consoleHandler.setLevel(Configuration.getConsoleLogLevel());
            consoleHandler.setFormatter(new SimpleFormatter());
            rootLogger.addHandler(consoleHandler);

            // Log initialization success
            Logger initLogger = Logger.getLogger(LoggingUtils.class.getName());
            initLogger.info("Logging system initialized");
        } catch (Exception e) {
            System.err.println("Failed to initialize logging: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static Logger getLogger(Class<?> clazz) {
        return Logger.getLogger(clazz.getName());
    }
}
