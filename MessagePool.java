
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;
import java.util.Set;

public class MessagePool {


    // As all process send/read messages from one shared message pool, Messages can be optionally 
    // dropped to simulate an unreliable network during testing.
    private static final Set<Message> messages = Collections.synchronizedSet(new HashSet<>());
    private static final Random random = new Random();
    private static volatile double dropProbability = 0.0;

    public static void send(Message msg) {
        // Each message send is independently dropped with the pre-set drop probability before
        // being added to the message pool queue.
        if (dropProbability > 0.0 && random.nextDouble() < dropProbability) {
            return;
        }
        synchronized (messages){
            messages.add(msg);
        }
    }

    public static Message receive(int to) {
        // Return one message for this process and remove it from the pool,
        // the ordering of messages ie which will arrive first may vary.
        synchronized (messages) {
            Iterator<Message> iterator = messages.iterator();
            while (iterator.hasNext()) {
                Message message = iterator.next();
                if (message.getTo() == to) {
                    iterator.remove();
                    return message;
                }
            }
            return null;
        }
    }

    public static void configureDropProbability(double probability) {
        // Round invalid inputs so probability always stays in [0.0, 1.0].
        dropProbability = Math.max(0.0, Math.min(1.0, probability));
    }

    public static void reset() {
        // Reset clears leftover messages/configurations from prior runs so
        // that scenarios are kept fully independent.
        synchronized (messages) {
            messages.clear();
        }
        dropProbability = 0.0;
    }

}
