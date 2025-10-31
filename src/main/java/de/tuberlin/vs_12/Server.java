package de.tuberlin.vs_12;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;


public class Server {
    private static final Logger logger = LoggingUtils.getLogger(Server.class);

    public static void main(String[] args) {
        try {
            Configuration.useConfigFile("./config.xml"); // TODO: Parse args and use either hardcoded values or the config file
            EventLoop eventLoop = new EventLoop();
            eventLoop.start();
            logger.info("EventLoop started successfully");
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to start EventLoop" + e.getMessage(), e);
        }
    }
}
