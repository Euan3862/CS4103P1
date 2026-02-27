
public class Message {
    private final int from;
    private final int to;
    private final MessageType messageType;
    private int ballotId;
    // Proposer must adopt highest previously accepted value reported in promises from acceptors.
    private int acceptedBallot = -1;
    private String consensusValue;

    public enum MessageType {dummy, value, acknowledge, prepare, accept, learn};

    Message(int from, int to, MessageType messageType) {
        this.from = from;
        this.to = to;
        this.messageType = messageType;
    }

    Message(int from, int to, MessageType messageType, int ballotId) {
        this.from = from;
        this.to = to;
        this.messageType = messageType;
        this.ballotId = ballotId;
    }

    Message(int from, int to, MessageType messageType, int ballotId, String consensusValue) {
        this.from = from;
        this.to = to;
        this.messageType = messageType;
        this.ballotId = ballotId;
        this.consensusValue = consensusValue;
    }

    Message(int from, int to, MessageType messageType, int ballotId, int acceptedBallot, String consensusValue) {
        this.from = from;
        this.to = to;
        this.messageType = messageType;
        this.ballotId = ballotId;
        this.acceptedBallot = acceptedBallot;
        this.consensusValue = consensusValue;
    }

    public int getFrom() {
        return this.from;
    }

    public int getTo() {
        return this.to;
    }

    public MessageType getMessageType() {
        return this.messageType;
    }

    public int getBallotId() {
        return this.ballotId;
    }

    public void setBallotId(int ballotId) {
        this.ballotId = ballotId;
    }

    public String getConsensusValue() {
        return this.consensusValue;
    }

    public void setConsensusValue(String consensusValue) {
        this.consensusValue = consensusValue;
    }

    public int getAcceptedBallot() {
        return this.acceptedBallot;
    }

    public void setAcceptedBallot(int acceptedBallot) {
        this.acceptedBallot = acceptedBallot;
    }
}
