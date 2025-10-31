package de.tuberlin.vs_12;

import org.junit.jupiter.api.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class FileWriterTest {

    private final String recipient = "abc@def.edu";
    private final String mailboxDirPath = "./mailboxes/" + recipient;

    @BeforeEach
    void setUp() throws IOException {
        // Clean up mailbox before each test
        File mailboxDir = new File(mailboxDirPath);
        if (mailboxDir.exists()) {
            for (File file : mailboxDir.listFiles()) {
                file.delete();
            }
            mailboxDir.delete();
        }
    }

    @Test
    void testSaveMailsCreatesMailboxAndFile() throws IOException {
        // Prepare a mock mail object
        Mail mail = new Mail();
        mail.setSender("gruppe12BESTE.edu");
        mail.addRecipient(recipient);
        mail.addData("This is a test email body.");
        mail.addData("It contains multiple lines,");
        mail.addData("just like a real email.");
        mail.addData("Regards,");
        mail.addData("Your Test");
        // Save the mail
        FileWriter writer = new FileWriter(mail);
        writer.saveMails();

        // Validate mailbox directory exists
        File mailboxDir = new File(mailboxDirPath);
        assertTrue(mailboxDir.exists(), "Mailbox directory should exist");
        assertTrue(mailboxDir.isDirectory(), "Mailbox should be a directory");

        // Validate at least one file exists
        File[] files = mailboxDir.listFiles();
        assertNotNull(files, "Files list should not be null");
        assertTrue(files.length > 0, "At least one mail file should exist");

        // Validate file content
        File savedMail = files[0];
        String content = Files.readString(savedMail.toPath());
        assertTrue(content.contains("This is a test email body."), "Mail content should match the written data");
    }
}
