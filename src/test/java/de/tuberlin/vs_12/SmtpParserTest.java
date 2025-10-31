package de.tuberlin.vs_12;

import org.junit.Test;
import static org.junit.Assert.*;

public class SmtpParserTest {

    @Test
    public void testCommandParsing() {
        assertEquals(Event.HELO_RECEIVED, SmtpParser.getCommand("HELO domain.com"));
        assertEquals(Event.MAIL_RECEIVED, SmtpParser.getCommand("MAIL FROM:sender@example.com"));
        assertEquals(Event.RCPT_RECEIVED, SmtpParser.getCommand("RCPT TO:user@example.com"));
        assertEquals(Event.DATA_COMMAND_RECEIVED, SmtpParser.getCommand("DATA"));
        assertEquals(Event.HELP_RECEIVED, SmtpParser.getCommand("HELP"));
        assertEquals(Event.QUIT_RECEIVED, SmtpParser.getCommand("QUIT"));
        assertEquals(Event.UNKNOWN_COMMAND, SmtpParser.getCommand("INVALID COMMAND"));
    }

    @Test
    public void testArgumentExtraction() {
        assertEquals("domain.com", SmtpParser.getArgument("HELO domain.com"));
        assertEquals("sender@example.com", SmtpParser.getArgument("MAIL FROM:sender@example.com"));
        assertEquals("user@example.com", SmtpParser.getArgument("RCPT TO:user@example.com"));
        assertNull(SmtpParser.getArgument("DATA"));
        assertNull(SmtpParser.getArgument("QUIT"));
    }

    @Test
    public void testNullInput() {
        assertEquals(Event.UNKNOWN_COMMAND, SmtpParser.getCommand(null));
        assertNull(SmtpParser.getArgument(null));
    }

    @Test
    public void testMalformedBracketInput() {
        assertNull(SmtpParser.getArgument("MAIL FROM:<sender@example.com>"));
        assertNull(SmtpParser.getArgument("RCPT TO:<user@example.com>"));
    }
}