package de.tuberlin.vs_12;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.io.IOException;

public class MessageProcessor {
    private static final Logger logger = LoggingUtils.getLogger(MessageProcessor.class);

    private boolean isValidRecipient(String recipient) {
        return Configuration.isValidRecipient(recipient);
    }

    private boolean isValidEmailAddress(String address) {
        return Configuration.isValidEmailAddress(address);
    }

    private void processEvent(Session session, Event event) throws IOException {
        String arg;

        if ((session.getState() == SessionState.WAIT_FOR_DATA || session.getState() == SessionState.PROCESSING_DATA) && (event == Event.DATA_RECEIVED )) {
            session.setState(event);
            session.addData(session.getMessage().getMessageAsString());
        }

        switch(event) {
            case HELO_RECEIVED:
                logger.log(Level.INFO, "Received a HELO event");
                arg = SmtpParser.getArgument(session.getMessage().getMessageAsString());
                if (arg != null) {
                    session.setState(event);
                    // store client domain name ?
                    session.setCurrentResponseStatus(SMTPResponseStatus.ACTION_COMPLETED);
                }

                break;
            case MAIL_RECEIVED:
                logger.log(Level.INFO, "Received a MAIL event");
                arg = SmtpParser.getArgument(session.getMessage().getMessageAsString());
                if (arg != null) {
                    if (!isValidEmailAddress(arg) || !session.setMailFrom(arg)) {
                        session.setCurrentResponseStatus(SMTPResponseStatus.SYNTAX_ERROR_PARAMS);
                        return;
                    }
                    session.setState(event);
                    session.setCurrentResponseStatus(SMTPResponseStatus.ACTION_COMPLETED);
                }
                break;
            case RCPT_RECEIVED:
                logger.log(Level.INFO, "Received a RCPT event");
                arg = SmtpParser.getArgument(session.getMessage().getMessageAsString());
                if (arg != null) {
                    if (!isValidEmailAddress(arg)) {
                        session.setCurrentResponseStatus(SMTPResponseStatus.MAILBOX_NAME_NOT_ALLOWED);
                        return;
                    }
                    if (!this.isValidRecipient(arg)) {
                        session.setCurrentResponseStatus(SMTPResponseStatus.MAILBOX_UNAVAILABLE);
                        return;
                    }
                    session.setState(event);
                    session.setRecipient(arg);

                    session.setCurrentResponseStatus(SMTPResponseStatus.ACTION_COMPLETED);
                }
                break;
            case DATA_COMMAND_RECEIVED:
                logger.log(Level.INFO, "Received a DATA command event");
                session.setState(event);
                session.setCurrentResponseStatus(SMTPResponseStatus.START_MAIL_INPUT);
                break;
            case END_OF_DATA_RECEIVED:
                logger.log(Level.INFO, "Received an END_OF_DATA_event");
                session.setState(event);
                session.setCurrentResponseStatus(SMTPResponseStatus.ACTION_COMPLETED);
                session.addData(session.getMessage().getMessageAsString()); // We need to save the last message as well
                break;
            case QUIT_RECEIVED:
                logger.log(Level.INFO, "Received a QUIT event");
                session.setState(event);
                session.setCurrentResponseStatus(SMTPResponseStatus.SERVICE_CLOSING);
                break;
            case HELP_RECEIVED:
                logger.log(Level.INFO, "Received a HELP event");
                session.setCurrentResponseStatus(SMTPResponseStatus.HELP_MESSAGE);
                break;
            default:
                logger.log(Level.WARNING,"Unknown SMTP command received from " + session.getRemoteAddress());
                session.setCurrentResponseStatus(SMTPResponseStatus.SYNTAX_ERROR_COMMAND);
                break;
        }

    }

    public void processMessage(Session session) throws IOException {
//        Event event = SmtpParser.getCommand(session.getMessage().getMessageAsString());
        Event event = session.getMessage().getEvent();

        if (event == Event.UNKNOWN_COMMAND || event == Event.ERROR_OCCURRED) {
            if (event == Event.UNKNOWN_COMMAND) {
                logger.log(Level.WARNING,"Unknown SMTP command received from " + session.getRemoteAddress());
                session.setCurrentResponseStatus(SMTPResponseStatus.SYNTAX_ERROR_COMMAND);
            } else { // ERROR_OCCURRED
                logger.log(Level.SEVERE,"Error occurred while processing command from " + session.getRemoteAddress());
                session.setCurrentResponseStatus(SMTPResponseStatus.ACTION_ABORTED_LOCAL_ERROR);
            }
        } else {
            // Process valid command...
            processEvent(session, event);
        }

    }
}
