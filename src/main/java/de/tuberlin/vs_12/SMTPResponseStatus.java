package de.tuberlin.vs_12;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SocketChannel;

// https://www.baeldung.com/java-enum-http-status
public enum SMTPResponseStatus {
    SYSTEM_STATUS(211, "System status, or system help reply"),
    HELP_MESSAGE(214, """
            Usage:
            Well defined protocol-handshake
            - HELO <Hostname>
            - MAIL FROM: <e-mail address of the sender>
            - RCPT TO: <e-mail address of the recipient>
            - DATA
            - <content of the e-mail, terminated with \\r\\n.\\r\\n>
            - QUIT
            - (HELP)"""),
    SERVICE_READY(220, "Simple Mail Transfer Service Ready"),
    SERVICE_CLOSING(221, "Service closing transmission channel"),
    ACTION_COMPLETED(250, "OK"),
    USER_NOT_LOCAL_WILL_FORWARD(251, "User not local; will forward to <forward-path>"),
    CANNOT_VERIFY_WILL_ATTEMPT(252, "Cannot VRFY user, but will accept message and attempt delivery"),
    START_MAIL_INPUT(354, "Start mail input; end with <CRLF>.<CRLF>"),
    SERVICE_UNAVAILABLE(421, "Service not available, closing transmission channel"),
    MAILBOX_UNAVAILABLE_BUSY(450, "User not active now"),
    ACTION_ABORTED_LOCAL_ERROR(451, "Requested action aborted: local error in processing"),
    INSUFFICIENT_STORAGE(452, "Requested action not taken: insufficient system storage"),
    SYNTAX_ERROR_COMMAND(500, "Syntax error, command unrecognized (This may include errors such as command line too long)"),
    SYNTAX_ERROR_PARAMS(501, "Syntax error in parameters or arguments"),
    COMMAND_NOT_IMPLEMENTED(502, "Command not implemented"),
    BAD_COMMAND_SEQUENCE(503, "Bad sequence of commands"),
    PARAM_NOT_IMPLEMENTED(504, "Command parameter not implemented"),
    MAILBOX_UNAVAILABLE(550, "Requested action not taken: mailbox unavailable (e.g., mailbox not found, no access, or command rejected for policy reasons)"),
    USER_NOT_LOCAL_TRY_FORWARD(551, "User not local; please try <forward-path>"),
    EXCEEDED_STORAGE(552, "Recipient storage full, try again in another transaction"),
    MAILBOX_NAME_NOT_ALLOWED(553, "Requested action not taken: mailbox name not allowed (e.g., mailbox syntax incorrect)"),
    TRANSACTION_FAILED(554, "Transaction failed"),
    UNKNOWN(-1, "Unknown Status"),

    DEFAULT(0, "");

    private final int code;
    private final String description;

    SMTPResponseStatus(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public static SMTPResponseStatus getStatusFromCode(int code) {
        for (SMTPResponseStatus status : SMTPResponseStatus.values()) {
            if (status.getCode() == code) {
                return status;
            }
        }
        return UNKNOWN;
    }
    public int getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public String toString(SocketChannel channel) throws IOException {
        //3 Fälle die ma channel braucht
        if(code == 220 || code == 221 || code == 421) {
            return code + " " + ((InetSocketAddress) channel.getRemoteAddress()).getHostName() + " " + description+ "\r\n";
        }
        return code + " " + " " + description+ "\r\n";
    }
}


