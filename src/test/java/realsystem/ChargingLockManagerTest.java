
package realsystem;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.util.concurrent.atomic.AtomicReference;

public class ChargingLockManagerTest {

    @Test
    public void testMultipleThreadsAccessChargingLock() throws Exception {

        ChargingLockManager lockManager = new ChargingLockManager();

        int numberOfThreads = 10;

        AtomicInteger activeThreads = new AtomicInteger(0);
        AtomicInteger maximumActiveThreads = new AtomicInteger(0);
        AtomicInteger completedTasks = new AtomicInteger(0);

        CountDownLatch ready = new CountDownLatch(numberOfThreads);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfThreads);

        List<Future<?>> futures = new ArrayList<>();

        try {

            // Create 10 worker tasks
            for (int i = 0; i < numberOfThreads; i++) {

                Future<?> future = executor.submit(() -> {

                    ready.countDown();

                    try {
                        start.await();

                        // Acquire the charging lock
                        lockManager.lock();

                        try {

                            int current =
                                    activeThreads.incrementAndGet();

                            maximumActiveThreads.accumulateAndGet(
                                    current, Math::max
                            );

                            System.out.println(
                                    Thread.currentThread().getName()
                                            + " entered critical section."
                            );

                            // Simulate charging request processing
                            Thread.sleep(100);

                            activeThreads.decrementAndGet();
                            completedTasks.incrementAndGet();

                        } finally {
                            // Release the charging lock
                            lockManager.unlock();
                        }

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                });

                futures.add(future);
            }

            // Wait until all threads are ready
            assertTrue(ready.await(5, TimeUnit.SECONDS));

            // Allow all threads to start competing for the lock
            start.countDown();

            // Wait for all tasks to finish
            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }

            // Verify the concurrency test results
            assertEquals(1, maximumActiveThreads.get());

            assertEquals(numberOfThreads, completedTasks.get());

            System.out.println("\n========== CONCURRENCY TEST RESULTS ==========");
            System.out.println("Total Worker Threads: " + numberOfThreads);
            System.out.println("Completed Tasks: " + completedTasks.get());
            System.out.println(
                    "Maximum Simultaneous Access: "
                            + maximumActiveThreads.get()
            );
            System.out.println("Test Passed!");
            System.out.println("==============================================");

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }


    @Test
    public void testChargingLockTimeout() throws Exception {

        ChargingLockManager lockManager = new ChargingLockManager();

        ExecutorService executor = Executors.newSingleThreadExecutor();

        try {

            // Main thread acquires and holds the lock
            lockManager.lock();

            System.out.println("Main thread acquired the charging lock.");

            // Another thread tries to acquire the same lock
            Future<Boolean> result = executor.submit(() ->
                    lockManager.tryLock(200, TimeUnit.MILLISECONDS)
            );

            // Check whether the second thread failed to acquire the lock
            boolean lockAcquired = result.get(2, TimeUnit.SECONDS);

            assertFalse(lockAcquired);

            System.out.println(
                    "Second thread could not acquire the lock within 200 ms."
            );

            System.out.println("Lock timeout test passed!");

        } finally {

            // Release the lock
            lockManager.unlock();

            executor.shutdownNow();
        }
    }


    @Test
    public void testThreadInterruptionWhileWaitingForLock()
            throws Exception {

        ChargingLockManager lockManager = new ChargingLockManager();

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        CountDownLatch workerStarted = new CountDownLatch(1);
        CountDownLatch interruptionCaught = new CountDownLatch(1);

        AtomicReference<Thread> waitingThread = new AtomicReference<>();

        try {

            // Main thread acquires and holds the lock
            lockManager.lock();

            System.out.println("Main thread acquired the charging lock.");

            // Start another thread that waits for the lock
            Future<Boolean> result = executor.submit(() -> {

                waitingThread.set(Thread.currentThread());
                workerStarted.countDown();

                try {

                    boolean acquired =
                            lockManager.tryLock(5, TimeUnit.SECONDS);

                    if (acquired) {
                        lockManager.unlock();
                    }

                    return false;

                } catch (InterruptedException e) {

                    System.out.println(
                            "Waiting thread was successfully interrupted."
                    );

                    interruptionCaught.countDown();

                    Thread.currentThread().interrupt();

                    return true;
                }
            });

            // Wait until the worker starts
            assertTrue(workerStarted.await(2, TimeUnit.SECONDS));

            // Confirm that the worker is actually waiting for the lock
            Thread worker = waitingThread.get();

            long deadline = System.nanoTime()
                    + TimeUnit.SECONDS.toNanos(2);

            while (worker.getState() != Thread.State.TIMED_WAITING
                    && worker.getState() != Thread.State.WAITING
                    && System.nanoTime() < deadline) {

                Thread.yield();
            }

            assertTrue(
                    worker.getState() == Thread.State.TIMED_WAITING
                            || worker.getState() == Thread.State.WAITING,
                    "Worker thread did not start waiting for the lock."
            );

            // Interrupt the waiting thread
            worker.interrupt();

            // Verify that InterruptedException was caught
            assertTrue(
                    interruptionCaught.await(2, TimeUnit.SECONDS),
                    "Worker did not catch InterruptedException."
            );

            assertTrue(result.get(2, TimeUnit.SECONDS));

            System.out.println("Thread interruption test passed!");

        } finally {

            // Release the lock
            lockManager.unlock();

            executor.shutdownNow();
        }
    }

}
