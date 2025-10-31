package de.tuberlin.vs_12;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FileWriter {
    private static final Logger logger = LoggingUtils.getLogger(FileWriter.class);
    private final String mailPath = "./mailboxes/";
    Mail mail;

    public FileWriter(Mail mail) {
        this.mail = mail;

        //if mailBoxesDir does not exist, create it
        File mailboxesDir = new File(mailPath);
        if (!mailboxesDir.exists()) {
            mailboxesDir.mkdirs();
        }
    }
    public void saveMails() throws IOException {
        for (String recipient : mail.getRecipients()) {
            //mailbox directory for every recipient, check if already exists
            File mailbox = new File(mailPath, recipient);
            if (!mailbox.exists()) {
                boolean created = mailbox.mkdirs();
                logger.log(Level.INFO, "Mailbox created!");
                if (!created) {
                    throw new IOException("Could not create mailbox for " + recipient);
                }
            }

            // Generate unique filename
            boolean fileCreated = false;
            File mailFile = null;
            Random random = new Random();

            //in case file with messageId exists already, we keep on trying until we find a unique number
            while (!fileCreated) {
                int messageId = random.nextInt(10000);
                String fileIdentifier = String.format("%s_%04d", mail.getSender(), messageId);
                //mailFile is <sender>_<message_id>, has the email data in it
                mailFile = new File(mailbox, fileIdentifier);
                fileCreated = mailFile.createNewFile();
                if(!fileCreated) {
                    logger.log(Level.INFO, "Oh no, File in Mailbox was no created... Try again");
                    continue;
                }
                logger.log(Level.INFO, fileIdentifier + "- File in Mailbox created! ");
            }

            try (RandomAccessFile aFile = new RandomAccessFile(mailFile, "rw");
                 //gets the FileChannel of our just created mailfil
                 FileChannel channel = aFile.getChannel()) {

                for (String line : mail.getData()) {
                    String oneLine = line;
                    byte[] dataAsBytes = oneLine.getBytes(StandardCharsets.US_ASCII);
                    //methodwrap wraps dataAsBytes in a buffer, so after that, it can be written to the channel
                    ByteBuffer dataInBuffer = ByteBuffer.wrap(dataAsBytes);
                    //now we write our dataInBuffer into our mailfile
                    channel.write(dataInBuffer);
                }
            }
        }
    }
}
