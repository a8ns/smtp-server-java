package de.tuberlin.vs_12;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;

public class Session {


    //TODO: Wir nehmen nur ByteBuffer von Message -> löschen
    //TODO: Fall wir wirklich Message Klasse haben wollen -> neue Klasse, Message in String, CharBuffer & ByteBuffer
    public class Message {
        public ByteBuffer buffer; // Text length
        boolean full;
        boolean crlfFlag;
        protected String strigifiedMessage;
        private Event event;

        public Message(ByteBuffer buffer, boolean b) {
            this.strigifiedMessage = "";
            this.buffer = buffer;
            this.full = b;
            this.crlfFlag = false;
        }

        public boolean isFull() {
            return full;
        }

//        public void setString(String message) {
//            this.message = message
//        }

        public String getMessageAsString() {
            return this.strigifiedMessage;
        }

        public Event getEvent() {
            return event;
        }

        public void setEvent(Event event) {
            this.event = event;
        }
    }

    private Mail mail;
    private SMTPResponseStatus currentResponseStatus;
    private StateMachine stateMachine;
    private SocketChannel channel;
    private Message message;
    private MessageProcessor messageProcessor;
    public  MessageWriter writer;
    public  MessageReader reader;


    //private MessageWriter fileWriter;
    //private CharBuffer fileBuffer;


    public Session(SocketChannel channel) {
        ByteBuffer buffer = ByteBuffer.allocate(1000);
        this.stateMachine = new StateMachine();
        this.currentResponseStatus = SMTPResponseStatus.SERVICE_READY;
        this.writer = new MessageWriter(channel);
        this.reader = new MessageReader(channel);
        this.channel = channel;
        this.message = new Message(buffer, false);
        this.messageProcessor = new MessageProcessor();
        createMail();
    }

    public void createMail() {
        mail = new Mail();
    }

    public Mail getMail() {
        return mail;
    }

    public boolean setMailFrom(String from) {
        if (from.length() > 129) {
            return false;
        } else {
            mail.setSender(from);
            return true;
        }
    }

    public void setRecipient(String recipient) {
        mail.addRecipient(recipient);
    }
    public void addData(String data) {
        mail.addData(data);
    }

    //TODO: Brauchen wir dies noch?
    public void writeBuffer() {
        // Write response into buffer
        // (Writer tracks how much it has written and what data is left)

        // If response was written/sent, reset Status
        currentResponseStatus = SMTPResponseStatus.DEFAULT;
    }

    public void readBuffer() {
        // Read bytes from channel in buffer and return immediately if nothing read
        int readBytes = 0;
        int oldPos = message.buffer.position();
        message.full = false;

        // If we dont have the current response status of DEFAULT, that means the writer is still writing smth
        if (currentResponseStatus != SMTPResponseStatus.DEFAULT) {
            return;
        }

        // If the buffer postion is not 0 that means the buffer must be in read mode
        if (message.buffer.position() == 0 && message.buffer.limit() != message.buffer.capacity()) {
            // We want write mode, so clear buffer
            message.buffer.clear();
        }

        try {
            readBytes = channel.read(message.buffer);
        } catch (IOException e) {
            // TODO: Handle IOException better ig
            message.setEvent(Event.ERROR_OCCURRED);
        }

        // Didnt read or cant because buffer full
        if (readBytes <= 0 && message.buffer.position() != message.buffer.capacity()) {
            return;
        } else {
            message.buffer.flip(); // To read mode
        }

        // Check if we are waiting for DATA right now
        boolean waitingForData = (this.getState() == SessionState.WAIT_FOR_DATA || this.getState() == SessionState.PROCESSING_DATA);

        // If the buffer is full, and we're not waiting for DATA return an error
        if (message.buffer.position() == message.buffer.limit() && !waitingForData) {
            message.setEvent(Event.ERROR_OCCURRED);
        }

        if (waitingForData) {
            // Set message state to full as we feed in every message
            message.full = true;

            // We read everything in the buffer into the message string, since its all DATA
            message.strigifiedMessage = StandardCharsets.US_ASCII.decode(message.buffer).toString();

            boolean fullDataEnd = message.strigifiedMessage.contains("\r\n.\r\n");
            boolean halfDataEnd = (message.crlfFlag && message.strigifiedMessage.startsWith(".\r\n"));
            int crlfLimit = 3; // 3 bytes as default case (for the case of a halfDataEnd)

            // Edge case: The end of DATA marker i.e. <CRLF>.<CRLF> is split over 2 packets
            // => 1. Packet: [DATA]<CRLF>
            //    2. Packet: .<CRLF>
            // To detect this and return the END_OF_DATA_RECEIVED event, we use a boolean flag
            message.crlfFlag = message.strigifiedMessage.endsWith("\r\n");

            // We check if the packet either contains the complete end of DATA marker
            // or just the second part but under the condition that the first part was in the last message
            if (fullDataEnd || halfDataEnd) {
                // If the end of DATA marker was found set corresponding event
                message.setEvent(Event.END_OF_DATA_RECEIVED);

                // Reset the ctrlFlag for possible future mails in the same Session
                message.crlfFlag = false;

                // Set the limit position to after the end of DATA marker
                // Since crlfLimit ist already set for halfDataEnd we only check/set it for fullDataEnd
                if (fullDataEnd) {
                    crlfLimit = message.strigifiedMessage.indexOf("\r\n.\r\n") + 5;
                }

                // Remove the end of DATA marker by cutting off the last 3 bytes
                // TODO: The leftover <CRLF> needs to get removed upon writing in file?
                // Yes, we could also just return an empty string, but then we have the inconsistency of sometimes having an unnecessary <CRLF> at the end of DATA
                message.strigifiedMessage = message.strigifiedMessage.substring(0, crlfLimit-3);

                // We clear beacuse its the last message of DATA TODO
                message.buffer.clear();
                return;
            } else {
                // If its not the end of DATA yet we set the corresponding status event
                message.setEvent(Event.DATA_RECEIVED);
                message.buffer.clear();
            }
            return;
        }

        // Find <CRLF> / "\r\n" in the buffer and save its position in crlfPos;
        for (int i = 0; i < message.buffer.limit(); i++) {
            byte b = message.buffer.get(i);
            if (b == '\r') {
                if (i+1 < message.buffer.limit()) {
                    byte b2 = message.buffer.get(i+1);
                    if (b2 == '\n') {
                        // Found CRLF, mark as full message
                        message.full = true;

                        // Save current position and prepare for string extraction
                        int crlfPos = i;

                        // Create a new limit up to the CRLF
                        message.buffer.limit(crlfPos);

                        // Decode only up to CRLF
                        message.strigifiedMessage = StandardCharsets.US_ASCII.decode(message.buffer).toString();

                        // Parse the current full message and set the retuned event
                        message.setEvent(SmtpParser.getCommand(message.strigifiedMessage));

                        // Since we need to reuse the buffer to responding to the client, compacting does not make sense, so we clear instead
                        message.buffer.clear();
                    
                        break;
                    }
                }
            }
        }

        // Set buffer in state to append more from channel
        if (!message.full) {
            message.buffer.position(oldPos + readBytes);
            message.buffer.limit(message.buffer.capacity());
        }
    }


    public void flipBuffer() {
        message.buffer.flip();
    }

    public String readInBuffer() {
        return  message.buffer.toString();
    }

    public void readMessage(Socket socket) {
    }

    public Message getMessage() {
        return message;
    }

    public void setMessageString(Message message) {

        //this.message.
    }

    public SessionState getState() {
        return stateMachine.getCurrentState();
    }

    public void setState(Event event) {
        stateMachine.processEvent(event);
    }
    public InetSocketAddress getRemoteAddress() throws IOException {
        return (InetSocketAddress) this.channel.getRemoteAddress();
    }
    public void setCurrentResponseStatus(int code) {
        this.currentResponseStatus = SMTPResponseStatus.getStatusFromCode(code);
    }
    public void setCurrentResponseStatus(SMTPResponseStatus status) {
        this.currentResponseStatus = status;
    }
    public String getCurrentResponseStatus() throws IOException {
        return this.currentResponseStatus.toString(channel);
    }
    public void processMessage() throws IOException {
        this.messageProcessor = new MessageProcessor();
        messageProcessor.processMessage(this);
    }

}
