
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Learner extends PaxosProcess {

    // learner receives accepted values from acceptors and needs majority support to decide if a consensus has been reached.
    private final List<Acceptor> acceptors;
    private final int majority;

    // Learners tracks progress by tracking, termination after consensus, and idle time for a proposal retry.
    private boolean subscriptionsSent = false;
    private boolean learnedConsensus = false;
    private int idleSteps = 0;

    // Store each acceptors latest vote to avoid any double counting, and also keep a reverse
    // map from (ballot,value) to the set of supporting acceptors so concensus (majority) checks are fast.
    private final Map<Integer, String> voteKeyByAcceptor = new HashMap<>();
    private final Map<String, Set<Integer>> supportersByVote = new HashMap<>();
    private static final int RESUBSCRIBE_INTERVAL_STEPS = 12;

    public Learner(List<Acceptor> acceptors) {
        this.processType = "Learner";
        this.acceptors = acceptors;
        this.majority = (acceptors.size() / 2) + 1;
    }

    @Override
    public boolean nextTask() {
        // Learners will receive one value and update vote counts, otherwise periodically send learn 'requests'.
        if (learnedConsensus) {
            return true;
        }

        Message msg = MessagePool.receive(this.getProcessId());
        if (msg != null) {
            this.log(msg);
            idleSteps = 0;
            Message.MessageType messageType = msg.getMessageType();
            switch (messageType) {
                case value: {
                    recordValue(msg);
                    String voteKey = voteKey(msg.getBallotId(), msg.getConsensusValue());
                    int support = supportersByVote.get(voteKey).size();
                    log("learned " + msg.getBallotId() + ":" + msg.getConsensusValue() + " (" + support + "/" + majority + ")");
                    if (support >= majority) {
                        log("*** Consensus! value is <" + msg.getConsensusValue() + "> ***");
                        learnedConsensus = true;
                        return true;
                    }
                } break;

                default: {
                    log("ignoring message <" + msg.getMessageType() + ">");
                }
            }
        } else {
            idleSteps++;
            if (!subscriptionsSent || idleSteps >= RESUBSCRIBE_INTERVAL_STEPS) {
                subscribeToAcceptors();
            }
        }
        return false;
    }

    // Resend learn requests after idle periods so that learners still receive updates if 
    // earlier learn/value messages were dropped
    private void subscribeToAcceptors() {
        if (acceptors.isEmpty()) {
            log("cannot subscribe: no acceptors configured");
            return;
        }
        for (Acceptor acceptor : acceptors) {
            MessagePool.send(new Message(this.getProcessId(),
                    acceptor.getProcessId(),
                    Message.MessageType.learn));
        }
        subscriptionsSent = true;
        idleSteps = 0;
    }

    // Each acceptor contributes ONLY one current vote so old vote is removed before new one.
    // to prevent double counting and a potential false consensus
    private void recordValue(Message msg) {
        String newVoteKey = voteKey(msg.getBallotId(), msg.getConsensusValue());
        String previousKey = voteKeyByAcceptor.put(msg.getFrom(), newVoteKey);

        if (previousKey != null && !previousKey.equals(newVoteKey)) {
            Set<Integer> previousSupporters = supportersByVote.get(previousKey);
            if (previousSupporters != null) {
                previousSupporters.remove(msg.getFrom());
            }
        }

        supportersByVote.computeIfAbsent(newVoteKey, ignored -> new HashSet<>()).add(msg.getFrom());
    }

    // Each vote is encoded as ballot and value so support is tracked per exact proposal round
    // and value combination which helps prevent ambiguity ie no cross-round mixing.
    private String voteKey(int ballotId, String value) {
        return ballotId + ":" + value;
    }
}
