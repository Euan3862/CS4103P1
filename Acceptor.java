
import java.util.HashSet;
import java.util.Set;

public class Acceptor extends PaxosProcess {

    // Store acceptors highest ballot ID promise and last accepted proposal to preserve process safety.
    private int promisedBallotId = -1;
    private int acceptedBallotId = -1;
    private String acceptedValue = null;
    private final Set<Integer> learnerIds = new HashSet<>();

    public Acceptor() {
        this.processType = "Acceptor";
    }

    @Override
    public boolean nextTask() {
        // Acceptor will process one inbound message and respond according to prepare/accept /learn rules.
        Message msg = MessagePool.receive(this.getProcessId());
        if (msg != null) {
            this.log(msg);
            Message.MessageType messageType = msg.getMessageType();
            switch (messageType) {
                case prepare: {
                    if (msg.getBallotId() >= promisedBallotId) {
                        promisedBallotId = msg.getBallotId();
                        log("ballot id " + promisedBallotId + " accepted");
                        sendAcknowledge(msg.getFrom());
                    } else {
                        log("ballot id " + msg.getBallotId() + " declined");
                    }
                } break;

                case accept: {
                    if (msg.getBallotId() >= promisedBallotId) {
                        promisedBallotId = msg.getBallotId();
                        acceptedBallotId = msg.getBallotId();
                        acceptedValue = msg.getConsensusValue();
                        log("accepted proposal <" + acceptedBallotId + ":" + acceptedValue + ">");
                        broadcastAcceptedValue();
                    } else {
                        log("accept declined for ballot id " + msg.getBallotId());
                    }
                } break;

                case learn: {
                    learnerIds.add(msg.getFrom());
                    if (acceptedValue != null) {
                        MessagePool.send(new Message(this.getProcessId(),
                                msg.getFrom(),
                                Message.MessageType.value,
                                acceptedBallotId,
                                acceptedValue));
                    }
                } break;

                default: {
                    log("ignoring message <" + msg.getMessageType() + ">");
                }
            }

        }
        // acceptor only sends messages in response to one received,
        // therefore it shouldn't be sending any first.
        
        return false;
    }

    // Send accepted values to learners as they only detect consensus if acceptors forward accepted values to them.
    private void broadcastAcceptedValue() {
        for (Integer learnerId : learnerIds) {
            MessagePool.send(new Message(this.getProcessId(),learnerId,Message.MessageType.value,acceptedBallotId,acceptedValue));
        }
    }
    // send acknowledge message which includes promised ballot plus any prior accepted (ballot,value) to maintain safety.
    private void sendAcknowledge(int proposerId) {
        MessagePool.send(new Message(this.getProcessId(),
                proposerId,
                Message.MessageType.acknowledge,
                promisedBallotId,
                acceptedBallotId,
                acceptedValue));
    }
}
