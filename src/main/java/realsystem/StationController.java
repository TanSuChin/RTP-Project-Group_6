
package realsystem;

import com.sun.net.httpserver.HttpExchange;
import java.util.concurrent.TimeUnit;

public class StationController {

    private static final ChargingLockManager lockManager =
            new ChargingLockManager();

    public static void processChargingRequest(HttpExchange exchange)
            throws Exception {

        boolean lockAcquired = false;

        try {
            // Wait up to 10 seconds to acquire the lock
            lockAcquired = lockManager.tryLock(10, TimeUnit.SECONDS);

            if (!lockAcquired) {
                System.out.println(
                        "Charging request could not acquire lock. Request timed out."
                );

                DashboardServer.sendJson(
                        exchange,
                        503,
                        "{\"error\":\"Charging station is busy. Please try again.\"}"
                );
                return;
            }

            System.out.println(
                    "Charging lock acquired by: "
                            + Thread.currentThread().getName()
            );

            DashboardServer.handleChargingRequest(exchange);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.out.println(
                    "Charging request interrupted while waiting for lock."
            );

            DashboardServer.sendJson(
                    exchange,
                    503,
                    "{\"error\":\"Charging request was interrupted.\"}"
            );

        } finally {

            if (lockAcquired) {
                lockManager.unlock();

                System.out.println(
                        "Charging lock released by: "
                                + Thread.currentThread().getName()
                );
            }
        }
    }
}
