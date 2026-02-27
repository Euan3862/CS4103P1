
import java.util.List;
import java.util.Set;
import java.util.HashSet;

public class Proposer extends PaxosProcess {

    // Proposer keeps track of its candidate value, current ballot, acceptor set, and size required for a majority.
    private final String initialProposal;
    private int currentBallotId;
    private final List<Acceptor> acceptors;
    private final int majority;

    // Tracking proposal progress such as promises, timeout idle steps, and retry count.
    private String proposalToSend;
    private final Set<Integer> promisedBy = new HashSet<>();
    private boolean prepareSent = false;
    private boolean acceptSent = false;
    private int highestAcceptedBallotSeen = -1;
    private int idleSteps = 0;
    private int retries = 0;

    // These constants define retry timing, total number of retries, and how far ballots jump on each retry.
    // I chose to use a large 'jump' value (1000) to guarantee new round ballot ID's are higher than old rounds,
    // and to ensure theres no deadlock/ contention between proposers.
    private static final int PREPARE_TIMEOUT_STEPS = 10;
    private static final int MAX_RETRIES = 5;
    private static final int BALLOT_INCREMENT = 1000;

    Proposer(List<Acceptor> acceptors, String proposal, int ballotId) {
        this.processType = "Proposer";
        this.acceptors = acceptors;
        this.initialProposal = proposal;
        this.proposalToSend = proposal;
        this.currentBallotId = ballotId;
        this.majority = (acceptors.size() / 2) + 1;
    }

    @Override
    public boolean nextTask() {
        // In each step Proposer receives one message, handles it, or else advance timeout/retry logic and possibly send message to acceptors.
        if (acceptors.isEmpty()) {
            log("cannot run: no acceptors configured");
            return true;
        }

        Message msg = MessagePool.receive(this.getProcessId());
        if (msg != null) {
            this.log(msg);
            idleSteps = 0;
            Message.MessageType messageType = msg.getMessageType();
            switch (messageType) {
                case acknowledge: {
                    if (msg.getBallotId() != currentBallotId || acceptSent) {
                        break;
                    }

                    if (promisedBy.add(msg.getFrom())) {
                        int acceptedBallot = msg.getAcceptedBallot();
                        if (acceptedBallot > highestAcceptedBallotSeen && msg.getConsensusValue() != null) {
                            highestAcceptedBallotSeen = acceptedBallot;
                            proposalToSend = msg.getConsensusValue();
                            log("adopted previously accepted value <" + proposalToSend + ">");
                        }
                    }

                    if (promisedBy.size() >= majority) {
                        log("received ballot majority for " + currentBallotId + ", sending accept");
                        sendAcceptRound();
                        acceptSent = true;
                        return true;
                    }
                } break;

                default: {
                    log("ignoring message <" + msg.getMessageType() + ">");
                }
            }

        } else {
            idleSteps++;
            if (!prepareSent) {
                sendPrepareRound();
            } else if (!acceptSent && idleSteps >= PREPARE_TIMEOUT_STEPS) {
                if (retries >= MAX_RETRIES) {
                    log("ending after retries exhausted with no majority");
                    return true;
                }
                retries++;
                currentBallotId += BALLOT_INCREMENT;
                proposalToSend = initialProposal;
                promisedBy.clear();
                highestAcceptedBallotSeen = -1;
                sendPrepareRound();
            }
        }
        return false;

    }

    // Prepare broadcast to all acceptors sent at round start, and again after timeout when no majority promise is reached.
    private void sendPrepareRound() {
        log("sending prepare for ballot " + currentBallotId + " (attempt " + (retries + 1) + ")");
        for (Acceptor acceptor : acceptors) {
            MessagePool.send(new Message(this.getProcessId(),
                    acceptor.getProcessId(),
                    Message.MessageType.prepare,
                    currentBallotId));
        }
        prepareSent = true;
        idleSteps = 0;
    }

    // Accept broadcast sent once a majority of acknowledge messages for the current ballot is collected.
    private void sendAcceptRound() {
        for (Acceptor acceptor : acceptors) {
            MessagePool.send(new Message(this.getProcessId(),
                    acceptor.getProcessId(),
                    Message.MessageType.accept,
                    currentBallotId,
                    proposalToSend));
        }
    }
}
