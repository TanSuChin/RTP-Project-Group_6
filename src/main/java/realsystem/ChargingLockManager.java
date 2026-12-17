
package realsystem;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class ChargingLockManager {

    // Lock interface implemented by ReentrantLock
    private final Lock chargingLock = new ReentrantLock(true);

    // Acquire the lock
    public void lock() {
        chargingLock.lock();
    }

    // Release the lock
    public void unlock() {
        chargingLock.unlock();
    }

    // Try to acquire the lock within a specified time
    public boolean tryLock(long timeout, TimeUnit unit)
            throws InterruptedException {
        return chargingLock.tryLock(timeout, unit);
    }
}
