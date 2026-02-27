
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Main {
    private static final Random rand = new Random();

    public static void main(String[] args) throws Exception {
        // Command line arguments used to choose scenario type where default keeps behavior simple and stable.
        String scenario = args.length > 0 ? args[0].toLowerCase() : "stable";
        ScenarioConfig config = ScenarioConfig.forName(scenario);

        // Reset all shared state before each run to prevent 'cross-run contamination' from old messages,
        // IDs, or reliability settings.
        MessagePool.reset();
        PaxosProcess.resetIds();
        MessagePool.configureDropProbability(config.dropProbability);

        int noOfAcceptors = config.noOfAcceptors;
        int noOfProposers = config.noOfProposers;
        int noOfLearners = config.noOfLearners;
        int maxProcessSteps = config.maxProcessSteps;

        List<Acceptor> acceptors = new ArrayList<>();
        for (int i = 0; i < noOfAcceptors; i++) {
            acceptors.add(new Acceptor());
        }

        String[] proposals = {"first", "second", "third", "fourth", "fifth"};

        List<Proposer> proposers = new ArrayList<>();
        for (int i = 0; i < noOfProposers; i++) {
            String proposal = proposals[i % proposals.length] + "_proposal_" + (i + 1); //Ensure proposers dont go out of bounds (max 5)
            proposers.add(new Proposer(scramble(acceptors), proposal, 1000 + i));
        }

        List<Learner> learners = new ArrayList<>();
        for (int i = 0; i < noOfLearners; i++) {
            learners.add(new Learner(scramble(acceptors)));
        }

        List<PaxosProcess> paxosProcesses = new ArrayList<>();
        paxosProcesses.addAll(proposers);
        paxosProcesses.addAll(acceptors);
        paxosProcesses.addAll(learners);

        System.out.println("scenario: " + config.name);
        System.out.println("acceptors=" + noOfAcceptors +
                ", proposers=" + noOfProposers +
                ", learners=" + noOfLearners +
                ", maxSteps=" + maxProcessSteps +
                ", messageDropProbability=" + config.dropProbability);

        ParallelRunner ps = new ParallelRunner();
        ps.runProcessesInParallel(paxosProcesses, maxProcessSteps, config.minDelayMs, config.maxDelayMs);

        // runProcessesInParallel doesn't return until the prescribed number of steps has been executed, so PaxosProcesses can be inspected here if desirable
        System.out.println("done");
    }

    private static <T> List<T> scramble(List<T> list) {
        List<T> copy = new ArrayList<>(list);
        List<T> res = new ArrayList<>();
        while (!copy.isEmpty()) {
            res.add(copy.remove(rand.nextInt(copy.size())));
        }
        return res;
    }

   // ScenarioConfig class is used to group together all parameters ie, number of proposers/acceptors/learners, message drop probability etc.
   // This allows each scenario/experiment to be selected easily by name, with one consistent configuration setup.
    private static class ScenarioConfig {
        private final String name;
        private final int noOfAcceptors;
        private final int noOfProposers;
        private final int noOfLearners;
        private final int maxProcessSteps;
        private final int minDelayMs;
        private final int maxDelayMs;
        private final double dropProbability;

        private ScenarioConfig(String name,
                               int noOfAcceptors,
                               int noOfProposers,
                               int noOfLearners,
                               int maxProcessSteps,
                               int minDelayMs,
                               int maxDelayMs,
                               double dropProbability) {
            this.name = name;
            this.noOfAcceptors = noOfAcceptors;
            this.noOfProposers = noOfProposers;
            this.noOfLearners = noOfLearners;
            this.maxProcessSteps = maxProcessSteps;
            this.minDelayMs = minDelayMs;
            this.maxDelayMs = maxDelayMs;
            this.dropProbability = dropProbability;
        }

        private static ScenarioConfig forName(String scenarioName) {
            // Scenarios: stable=baseline, contention=many proposers, lossy=moderate drops, harsh=high message drops, highContention= many proposers with low latency.
            switch (scenarioName) {
                case "contention":
                    // More proposers competing, no packet loss.
                    return new ScenarioConfig("contention", 5, 4, 3, 260, 150, 500, 0.0);
                case "lossy":
                    // Message drop to test resilience and proposer retries.
                    return new ScenarioConfig("lossy", 5, 4, 3, 360, 150, 550, 0.20);
                case "harsh":
                    // Very unreliable transport to demonstrate possible non-termination/no consensus in bounded steps.
                    return new ScenarioConfig("harsh", 5, 4, 3, 220, 150, 550, 0.45);
                case "highcontention":
                    // High-contention with many active proposers and short delays to increase overlap/interference between rounds,
                    // but showing that consensus may still be reached. (within the step bound)
                    return new ScenarioConfig("highcontention", 10, 5, 2, 1000, 5, 10, 0.0);
                case "stable":
                default:
                    return new ScenarioConfig("stable", 3, 3, 2, 200, 120, 450, 0.0);
            }
        }
    }
}
