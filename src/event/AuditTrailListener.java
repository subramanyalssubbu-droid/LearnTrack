package event;

import java.util.Map;
import java.util.TreeMap;
import model.Task;

public final class AuditTrailListener implements TaskEventListener {
    private final Map<String, Integer> counts = new TreeMap<>();

    @Override
    public synchronized void onEvent(String eventType, Task task) {
        counts.merge(eventType, 1, Integer::sum);
    }

    public synchronized int count(String eventType) {
        return counts.getOrDefault(eventType, 0);
    }
}
