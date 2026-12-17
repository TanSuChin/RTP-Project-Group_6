
package realsystem;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;

public class ChargingMonitor {

    // Store the charging thread for each vehicle.
    private static final ConcurrentMap<String, Thread> chargingThreads =
            new ConcurrentHashMap<>();

    // Register a charging thread.
    public static void registerThread(String vehicleId, Thread thread) {

        chargingThreads.put(vehicleId, thread);

        System.out.println(
                vehicleId + " thread registered: " + thread.getName()
        );
    }

    // Remove a charging thread after its task finishes.
    public static void unregisterThread(String vehicleId) {

        chargingThreads.remove(vehicleId);

        System.out.println(
                vehicleId + " thread unregistered."
        );
    }

    // Check whether a vehicle's charging thread is alive.
    public static boolean isThreadAlive(String vehicleId) {

        Thread thread = chargingThreads.get(vehicleId);

        return thread != null && thread.isAlive();
    }

    // Retrieve the current status of all registered charging threads.
    public static Map<String, String> getThreadStatuses() {

        Map<String, String> statuses = new ConcurrentHashMap<>();

        chargingThreads.forEach((vehicleId, thread) -> {

            statuses.put(
                    vehicleId,
                    thread.isAlive()
                            ? thread.getState().toString()
                            : "TERMINATED"
            );
        });

        return statuses;
    }

    // Detect deadlocked threads in the application.
    public static List<String> detectDeadlocks() {

        List<String> deadlockedThreads = new ArrayList<>();

        ThreadMXBean threadBean =
                ManagementFactory.getThreadMXBean();

        long[] threadIds = threadBean.findDeadlockedThreads();

        if (threadIds == null) {

            System.out.println("No deadlocks detected.");

            return deadlockedThreads;
        }

        ThreadInfo[] threadInfos =
                threadBean.getThreadInfo(threadIds);

        for (ThreadInfo info : threadInfos) {

            String details =
                    "Thread: " + info.getThreadName()
                            + " | State: " + info.getThreadState()
                            + " | Waiting for lock: " + info.getLockName();

            deadlockedThreads.add(details);

            System.out.println("DEADLOCK DETECTED: " + details);
        }

        return deadlockedThreads;
    }
}
