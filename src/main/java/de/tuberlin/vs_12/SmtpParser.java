package de.tuberlin.vs_12;

/**
 * Stateless parser for SMTP commands.
 */
public class SmtpParser {

    /**
     * Returns the SMTP command type from the input line.
     */
    public static Event getCommand(String line) {
        if (line == null) return Event.ERROR_OCCURRED;
    
        line = line.trim();
        String upperLine = line.toUpperCase();
    
        // Check if the beginning of the commands matches
        if (upperLine.equals("DATA")) return Event.DATA_COMMAND_RECEIVED;
        if (upperLine.equals("HELP")) return Event.HELP_RECEIVED;
        if (upperLine.equals("QUIT")) return Event.QUIT_RECEIVED;
        if (upperLine.equals(".")) return Event.END_OF_DATA_RECEIVED;
    
        // Check for HELO
        if (upperLine.matches("HELO\\s+.*")) {
            if (getArgument(line).isEmpty()) return Event.ERROR_OCCURRED;
            return Event.HELO_RECEIVED;
        }
        
        // Check for MAIL FROM:
        if (upperLine.matches("MAIL\\s+FROM:.*")) {
            if (getArgument(line).isEmpty()) return Event.ERROR_OCCURRED;
            return Event.MAIL_RECEIVED;
        }
        
        // Check for RCPT TO:
        if (upperLine.matches("RCPT\\s+TO:.*")) {
            if (getArgument(line).isEmpty()) return Event.ERROR_OCCURRED;
            return Event.RCPT_RECEIVED;
        }
    
        return Event.UNKNOWN_COMMAND;
    }

    /**
     * Extracts the argument from a command line.
     */
    public static String getArgument(String line) {
        if (line == null) return null;
    
        line = line.trim();
        
        // Using regex patterns with \\s+ to match one or more whitespace characters
        if (line.toUpperCase().matches("HELO\\s+.*")) {
            return line.replaceFirst("(?i)HELO\\s+", "").trim();
        }
        
        if (line.toUpperCase().matches("MAIL\\s+FROM:.*")) {
            return line.replaceFirst("(?i)MAIL\\s+FROM:", "").trim();
        }
        
        if (line.toUpperCase().matches("RCPT\\s+TO:.*")) {
            return line.replaceFirst("(?i)RCPT\\s+TO:", "").trim();
        }
        
        return null;
    }
}
