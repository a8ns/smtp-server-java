package de.tuberlin.vs_12;

import java.util.ArrayList;
import java.util.logging.Logger;

public class Mail {
    boolean fullStatus = false;
    private String sender;
    private final ArrayList<String> recipients;
    private final ArrayList<String> data; // array of lines

    // Setup Mail
    public Mail(){
        this.recipients = new ArrayList<>();
        this.data = new ArrayList<>();
    }

    public String getSender() {
        return sender;
    }

    public ArrayList<String> getRecipients() {
        return recipients;
    }

    public ArrayList<String> getData() {
        return data;
    }

    // Gets set to true, whenever the DATA block of a mail is finished

    //wann brauchen wir das genau??
    public void setFullStatus(boolean fullStatus) {
        this.fullStatus = fullStatus;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    // Adds a recipent to the Mail object. Returns an integer status code
    public SMTPResponseStatus addRecipient(String newRecipient) {
        if (recipients.size() > 100) {
            return SMTPResponseStatus.EXCEEDED_STORAGE; // Error: Too many recipients
        }

        if (newRecipient.length() > 129) { // 64 char user + 1 @ + 64 char domain
            return SMTPResponseStatus.SYNTAX_ERROR_COMMAND; // Error: Line (in this case recipient) too long
        }

        // We ignore duplicate recpients
        if (!recipients.contains(newRecipient)) {
            this.recipients.add(newRecipient);
        }
        return SMTPResponseStatus.DEFAULT; // Success
    }

    // Adds a data line to the Mail object. Returns an integer status code
    public SMTPResponseStatus addData(String line) {
        if (line.length() > 1000) {
            return SMTPResponseStatus.SYNTAX_ERROR_COMMAND; // Error: Line too long
        }

        this.data.add(line);
        return SMTPResponseStatus.DEFAULT; // Success
    }

    public String toString() {
        return String.join("", this.getData());
//
//        String result = new String();
//        for (String dataString: this.data) {
//            result += dataString;
//        }
    }
}


