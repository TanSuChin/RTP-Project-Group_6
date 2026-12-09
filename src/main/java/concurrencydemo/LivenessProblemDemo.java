package concurrencydemo;
// In LivenessProblemDemo.java, we demonstrate a deadlock situation where two threads hold different resources and wait for each other to release them.
// Scenario: Vehicle EV-1008 locks Port 01 to prepare for charging and requests electricity from the Power Grid,
// while System Diagnostic simultaneously locks the Power Grid to check its health and tries to lock Port 01 to test the port connection.
// As a result, neither thread can continue executing.
// In our actual EV Charging Station system, we use PostgreSQL row-level locking with FOR UPDATE SKIP LOCKED to coordinate concurrent database access and reduce waiting conflicts.
// This helps manage concurrency, although it does not eliminate every possible deadlock.

public class LivenessProblemDemo {

    private static final Object port1 = new Object();
    private static final Object powerGrid = new Object();

    public static void main(String[] args) {

        Thread thread1 = new Thread(() -> {

            synchronized (port1) {

                System.out.println("Vehicle EV-1008 locked Port 01 to start charging");

                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                System.out.println("Vehicle EV-1008 waiting for Power Grid to request electricity...");

                synchronized (powerGrid) {
                    System.out.println("Vehicle EV-1008 connected to Power Grid and started charging");
                }
            }

        }, "Vehicle-EV1008-Thread");

        Thread thread2 = new Thread(() -> {

            synchronized (powerGrid) {

                System.out.println("System Diagnostic locked Power Grid to check supply health");

                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                System.out.println("System Diagnostic waiting for Port 01 to check connection...");

                synchronized (port1) {
                    System.out.println("System Diagnostic locked Port 01 and verified connection");
                }
            }

        }, "System-Diagnostic-Thread");

        thread1.start();
        thread2.start();
    }
}
