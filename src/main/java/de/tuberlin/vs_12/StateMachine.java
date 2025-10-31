package de.tuberlin.vs_12;

import java.util.EnumMap;
import java.util.Map;

//source:  https://alanrb.medium.com/implementing-a-state-machine-in-java-for-backend-systems-26bd7e724108
public class StateMachine {
    private SessionState currentState;
    private final Map<SessionState, Map<Event, SessionState>> transitions;

    public StateMachine() {
        this.currentState = SessionState.INITIAL_STATE; // Initial state
        this.transitions = new EnumMap<>(SessionState.class);
        initializeTransitions();
    }
    private void initializeTransitions() {

        /* INITIAL_STATE => WAIT_FOR_HELO */
        transitions.put(SessionState.INITIAL_STATE, new EnumMap<>(Event.class));
        transitions.get(SessionState.INITIAL_STATE).put(Event.CONNECTED, SessionState.WAIT_FOR_HELO);

        /* WAIT_FOR_HELO => WAIT_FOR_MAIL */
        transitions.put(SessionState.WAIT_FOR_HELO, new EnumMap<>(Event.class));
        transitions.get(SessionState.WAIT_FOR_HELO).put(Event.HELO_RECEIVED, SessionState.WAIT_FOR_MAIL);

        /* WAIT_FOR_MAIL => WAIT_FOR_RCPT */
        transitions.put(SessionState.WAIT_FOR_MAIL, new EnumMap<>(Event.class));
        transitions.get(SessionState.WAIT_FOR_MAIL).put(Event.MAIL_RECEIVED, SessionState.WAIT_FOR_RCPT);

        /* WAIT_FOR_RCPT => WAIT_FOR_DATA_COMMAND */
        transitions.put(SessionState.WAIT_FOR_RCPT, new EnumMap<>(Event.class));
        transitions.get(SessionState.WAIT_FOR_RCPT).put(Event.RCPT_RECEIVED, SessionState.WAIT_FOR_DATA_COMMAND);


        /* WAIT_FOR_DATA_COMMAND => WAIT_FOR_DATA or WAIT_FOR_DATA_COMMAND */
        transitions.put(SessionState.WAIT_FOR_DATA_COMMAND, new EnumMap<>(Event.class));
        transitions.get(SessionState.WAIT_FOR_DATA_COMMAND).put(Event.RCPT_RECEIVED, SessionState.WAIT_FOR_DATA_COMMAND);
        transitions.get(SessionState.WAIT_FOR_DATA_COMMAND).put(Event.DATA_COMMAND_RECEIVED, SessionState.WAIT_FOR_DATA);

        /* WAIT_FOR_DATA => PROCESSING_DATA */
        transitions.put(SessionState.WAIT_FOR_DATA, new EnumMap<>(Event.class));
        transitions.get(SessionState.WAIT_FOR_DATA).put(Event.DATA_RECEIVED, SessionState.PROCESSING_DATA);
        transitions.get(SessionState.WAIT_FOR_DATA).put(Event.END_OF_DATA_RECEIVED, SessionState.COMPLETING_TRANSACTION);

        /* PROCESSING_DATA => PROCESSING_DATA */
        transitions.put(SessionState.PROCESSING_DATA, new EnumMap<>(Event.class));
        transitions.get(SessionState.PROCESSING_DATA).put(Event.DATA_RECEIVED, SessionState.PROCESSING_DATA);
        /* PROCESSING_DATA => COMPLETING_TRANSACTION */
        transitions.get(SessionState.PROCESSING_DATA).put(Event.END_OF_DATA_RECEIVED, SessionState.COMPLETING_TRANSACTION);

        /* COMPLETING_TRANSACTION => INITIAL_STATE */
        transitions.put(SessionState.COMPLETING_TRANSACTION, new EnumMap<>(Event.class));
        transitions.get(SessionState.COMPLETING_TRANSACTION).put(Event.MAIL_PROCESSED, SessionState.INITIAL_STATE);

        transitions.put(SessionState.DISCONNECTED, new EnumMap<>(Event.class));

        // transitions for events like QUIT and ERROR
        for (SessionState state : SessionState.values()) {
            if (!transitions.containsKey(state)) {
                transitions.put(state, new EnumMap<>(Event.class));
            }
            transitions.get(state).put(Event.ERROR_OCCURRED, SessionState.INITIAL_STATE);
            transitions.get(state).put(Event.QUIT_RECEIVED, SessionState.DISCONNECTED);

        }
    }
    public SessionState getCurrentState() {
        return currentState;
    }

    public boolean isDisconnected() {
        return currentState == SessionState.DISCONNECTED;
    }

    public void processEvent(Event event) {
        // HELP doesn't change State
        if (event == Event.HELP_RECEIVED) {
            // Just return without changing state
            return;
        }
        Map<Event, SessionState> stateTransitions = transitions.get(currentState);
        if (stateTransitions != null && stateTransitions.containsKey(event)) {
            this.currentState = stateTransitions.get(event);
        } else {
            throw new IllegalStateException("Invalid event: " + event + " for current state: " + currentState);
        }
    }

}
