package de.tuberlin.vs_12;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.*;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class SmtpServerTest {

    private static ExecutorService serverExecutor;
    private Socket socket;
    private BufferedReader reader;
    private BufferedWriter writer;
    private static final Logger logger = LoggingUtils.getLogger(SmtpServerTest.class);

    @BeforeAll
    public static void startServer() {
        // Start the server in a separate thread
        serverExecutor = Executors.newSingleThreadExecutor();
        serverExecutor.submit(() -> {
            try {
                // Use the config file path
                Configuration.useConfigFile("./config.xml");
                EventLoop eventLoop = new EventLoop();
                eventLoop.start();
                logger.info("EventLoop started successfully for tests");
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Failed to start EventLoop for tests: " + e.getMessage(), e);
            }
        });

        // Give the server some time to start up
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            logger.log(Level.WARNING, "Server startup sleep interrupted", e);
        }
    }

    @AfterAll
    public static void stopServer() {
        // Shutdown the server executor
        if (serverExecutor != null) {
            serverExecutor.shutdownNow();
            try {
                if (!serverExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    logger.warning("Server executor did not terminate in time");
                }
            } catch (InterruptedException e) {
                logger.log(Level.WARNING, "Server shutdown interrupted", e);
            }
        }
    }

    @BeforeEach
    public void setup() throws IOException {
        // Note: Using the port from the config (9999) rather than Configuration.getPort()
        // since we know what it is from the XML
        socket = new Socket("localhost", 9999);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
    }

    @AfterEach
    public void cleanup() throws IOException {
        if (writer != null) writer.close();
        if (reader != null) reader.close();
        if (socket != null) socket.close();
    }

    // The rest of your test methods remain unchanged

    private String sendCommand(String command) throws IOException {
        writer.write(command + "\r\n");
        writer.flush();
        return reader.readLine();
    }

    @Test
    public void testValidSmtpSession() throws IOException {
        String greeting = reader.readLine();
        assertTrue(greeting.startsWith("220"), "Expected 220 greeting");

        assertTrue(sendCommand("HELO localhost").startsWith("250"));
        assertTrue(sendCommand("MAIL FROM:test@example.com").startsWith("250"));
        assertTrue(sendCommand("RCPT TO:abc@def.edu").startsWith("250"));
        assertTrue(sendCommand("DATA").startsWith("354"));

        writer.write("Subject: Test Email\r\n");
        writer.write("\r\nThis is the body.\r\n.\r\n");
        writer.flush();
        assertTrue(reader.readLine().startsWith("250"));

        assertTrue(sendCommand("QUIT").startsWith("221"));
    }


    @Test
    public void testInvalidCommand() throws IOException {
        reader.readLine(); // greeting

        String response = sendCommand("FOOBAR");
        assertTrue(response.startsWith("500") || response.startsWith("502"), "Expected error for invalid command");
    }

    @Test
    public void testBadCommandSequence() throws IOException {
        reader.readLine(); // greeting

        sendCommand("HELO localhost");
        String response = sendCommand("DATA");
        assertTrue(response.startsWith("503"), "Expected 503 for bad command sequence");
    }
    
    @Test
    public void testMalformedEmail() throws IOException {
        reader.readLine(); // greeting
        
        sendCommand("HELO localhost");
        String response = sendCommand("MAIL FROM:test@invalid");
        assertTrue(response.startsWith("501"), "Expected 501 for malformed email address");
    }
    
    @Test
    public void testLongEmailAddress() throws IOException {
        reader.readLine(); // greeting
        
        sendCommand("HELO localhost");
        
        // Create email with a very long local part (exceeding typical limits)
        StringBuilder longEmail = new StringBuilder("MAIL FROM:");
        for (int i = 0; i < 300; i++) {
            longEmail.append("a");
        }
        longEmail.append("@example.com");
        
        String response = sendCommand(longEmail.toString());
        assertTrue(response.startsWith("501") || response.startsWith("500"), 
                  "Syntax error, command unrecognized (This may include errors such as command line too long)");
    }
    
    @Test
    public void testMultipleRecipients() throws IOException {
        reader.readLine(); // greeting
        
        assertTrue(sendCommand("HELO localhost").startsWith("250"));
        assertTrue(sendCommand("MAIL FROM:test@example.com").startsWith("250"));
        assertTrue(sendCommand("RCPT TO:abc@def.edu").startsWith("250"));
        assertTrue(sendCommand("RCPT TO:ghi@jkl.com").startsWith("250"));
        assertTrue(sendCommand("RCPT TO:nmo@pqr.gov").startsWith("250"));
        assertTrue(sendCommand("DATA").startsWith("354"));
        
        writer.write("Subject: Test Email\r\n");
        writer.write("\r\nThis is the body.\r\n.\r\n");
        writer.flush();
        assertTrue(reader.readLine().startsWith("250"));
    }
    
    @Test
    public void testLargeEmailBody() throws IOException {
        reader.readLine(); // greeting
        
        assertTrue(sendCommand("HELO localhost").startsWith("250"));
        assertTrue(sendCommand("MAIL FROM:test@example.com").startsWith("250"));
        assertTrue(sendCommand("RCPT TO:abc@def.edu").startsWith("250"));
        assertTrue(sendCommand("DATA").startsWith("354"));
        
        // Write header
        writer.write("Subject: Large Email Test\r\n\r\n");
        
        // Write a large body (5MB of data)
        for (int i = 0; i < 5000; i++) {
            StringBuilder line = new StringBuilder();
            for (int j = 0; j < 1000; j++) {
                line.append("X");
            }
            writer.write(line.toString() + "\r\n");
            writer.flush();
        }
        
        writer.write(".\r\n");
        writer.flush();
        assertTrue(reader.readLine().startsWith("250"));
    }
    
    @Test
    public void testDotEscaping() throws IOException {
        reader.readLine(); // greeting
        
        assertTrue(sendCommand("HELO localhost").startsWith("250"));
        assertTrue(sendCommand("MAIL FROM:test@example.com").startsWith("250"));
        assertTrue(sendCommand("RCPT TO:abc@def.edu").startsWith("250"));
        assertTrue(sendCommand("DATA").startsWith("354"));
        
        writer.write("Subject: Dot Escaping Test\r\n\r\n");
        writer.write("This line starts with a dot: .This should be escaped\r\n");
        writer.write("..This line starts with two dots\r\n");
        writer.write("This is a normal line.\r\n");
        writer.write(".\r\n");
        writer.flush();
        
        assertTrue(reader.readLine().startsWith("250"));
    }
    
    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    public void testTimeout() throws IOException {
        reader.readLine(); // greeting
        
        assertTrue(sendCommand("HELO localhost").startsWith("250"));
        
        // Wait for server timeout (if implemented)
        try {
            Thread.sleep(5000);  // Wait 5 seconds
            String response = sendCommand("MAIL FROM:test@example.com");
            // If we get here, the server didn't time out
            assertTrue(response.startsWith("250"));
        } catch (InterruptedException e) {
            fail("Test interrupted");
        } catch (IOException e) {
            // Expected if server closed connection due to timeout
        }
    }
    
    @Test
    public void testEmptyFrom() throws IOException {
        reader.readLine(); // greeting
        
        sendCommand("HELO localhost");
        String response = sendCommand("MAIL FROM:");
        // RFC 5321 requires support for null sender (bounce messages)
        assertTrue(response.startsWith("250"), "Empty sender should be allowed");
    }
    
    @Test
    public void testMaximumLineLength() throws IOException {
        reader.readLine(); // greeting
        
        // RFC 5321 requires handling lines up to 1000 characters
        StringBuilder longCommand = new StringBuilder("HELO ");
        for (int i = 0; i < 990; i++) {
            longCommand.append("a");
        }
        
        String response = sendCommand(longCommand.toString());
        assertTrue(response.startsWith("250"), "Server should handle long lines (up to 1000 chars)");
    }
    
    @Test
    public void testTooLongLine() throws IOException {
        reader.readLine(); // greeting
        
        // Create command exceeding the 1000 character limit
        StringBuilder tooLongCommand = new StringBuilder("HELO ");
        for (int i = 0; i < 1200; i++) {
            tooLongCommand.append("a");
        }
        
        String response = sendCommand(tooLongCommand.toString());
        assertTrue(response.startsWith("500") || response.startsWith("501"),
                  "Server should reject lines exceeding 1000 chars");
    }
    
    @Test
    public void testCommandCase() throws IOException {
        reader.readLine(); // greeting
        
        // SMTP commands should be case-insensitive
        assertTrue(sendCommand("helo localhost").startsWith("250"));
        assertTrue(sendCommand("MAIL from:test@example.com").startsWith("250"));
        assertTrue(sendCommand("rcpt TO:abc@def.edu").startsWith("250"));
    }
    
    @Test
    public void testUTF8InContent() throws IOException { // TODO: No? It should only allow ASCII
        reader.readLine(); // greeting
        
        assertTrue(sendCommand("HELO localhost").startsWith("250"));
        assertTrue(sendCommand("MAIL FROM:test@example.com").startsWith("250"));
        assertTrue(sendCommand("RCPT TO:abc@def.edu").startsWith("250"));
        assertTrue(sendCommand("DATA").startsWith("354"));
        
        writer.write("Subject: UTF-8 Test ñáéíóú\r\n");
        writer.write("Content-Type: text/plain; charset=utf-8\r\n");
        writer.write("\r\n");
        writer.write("Unicode content: 你好, こんにちは, Привет\r\n");
        writer.write(".\r\n");
        writer.flush();
        
        String response = reader.readLine();
        assertTrue(response.startsWith("250"), "Server should accept UTF-8 content");
    }
    
    @Test
    public void testWhitespaceHandling() throws IOException {
        reader.readLine(); // greeting
        
        // SMTP should be tolerant of extra whitespace
        assertTrue(sendCommand("HELO  localhost").startsWith("250"));
        assertTrue(sendCommand("MAIL  FROM:test@example.com").startsWith("250"));
        assertTrue(sendCommand("RCPT  TO: abc@def.edu").startsWith("250"));
    }
    
    /* @Test
    public void testPipelining() throws IOException {
        reader.readLine(); // greeting
        
        // Send multiple commands at once without waiting for responses
        writer.write("HELO localhost\r\n");
        writer.write("MAIL FROM:test@example.com>\r\n");
        writer.write("RCPT TO:recipient@example.com>\r\n");
        writer.flush();
        
        // Read responses
        String heloResponse = reader.readLine();
        String mailResponse = reader.readLine();
        String rcptResponse = reader.readLine();
        
        assertTrue(heloResponse.startsWith("250"));
        assertTrue(mailResponse.startsWith("250"));
        assertTrue(rcptResponse.startsWith("250"));
    } */
    
    @Test
    public void testTrailingWhitespace() throws IOException {
        reader.readLine(); // greeting
        
        // Commands with trailing whitespace should be accepted
        assertTrue(sendCommand("HELO localhost  ").startsWith("250"));
        assertTrue(sendCommand("MAIL FROM:test@example.com  ").startsWith("250"));
    }
    
    /* @Test
    public void testServerShutdown() throws IOException {
        reader.readLine(); // greeting
        
        // Test graceful handling of server-initiated disconnection
        Socket tempSocket = null;
        BufferedReader tempReader = null;
        
        try {
            // Create a second connection
            tempSocket = new Socket("localhost", 2525);
            tempReader = new BufferedReader(new InputStreamReader(tempSocket.getInputStream()));
            tempReader.readLine(); // greeting
            
            // Continue normal communication on main connection
            assertTrue(sendCommand("HELO localhost").startsWith("250"));
            
            // If your server has a way to trigger shutdown, you could invoke it here
            // For testing purposes, we just verify both connections are still alive
            assertTrue(sendCommand("NOOP").startsWith("250"));
        } finally {
            if (tempReader != null) tempReader.close();
            if (tempSocket != null) tempSocket.close();
        }
    } */
    
    @Test
    public void testMultipleSessions() throws IOException {
        // Test the server can handle multiple connections in sequence
        for (int i = 0; i < 3; i++) {
            Socket sessionSocket = null;
            BufferedReader sessionReader = null;
            BufferedWriter sessionWriter = null;
            
            try {
                sessionSocket = new Socket("localhost", Configuration.getPort());
                sessionReader = new BufferedReader(new InputStreamReader(sessionSocket.getInputStream()));
                sessionWriter = new BufferedWriter(new OutputStreamWriter(sessionSocket.getOutputStream()));
                
                String greeting = sessionReader.readLine();
                assertTrue(greeting.startsWith("220"));
                
                sessionWriter.write("QUIT\r\n");
                sessionWriter.flush();
                String quitResponse = sessionReader.readLine();
                assertTrue(quitResponse.startsWith("221"));
            } finally {
                if (sessionWriter != null) sessionWriter.close();
                if (sessionReader != null) sessionReader.close();
                if (sessionSocket != null) sessionSocket.close();
            }
        }
    }
}