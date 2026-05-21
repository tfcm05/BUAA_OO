import com.oocourse.elevator1.PersonRequest;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class PassengersQueue {
    private final PriorityQueue<PersonRequest> passengersQueue = new PriorityQueue<>(Comparator.comparingInt(PersonRequest::getPriority));
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final Condition condition = lock.writeLock().newCondition();
    private boolean isEnd = false;

    public void wait(PersonRequest passenger) {
        lock.writeLock().lock();
        try {
            passengersQueue.add(passenger);
            condition.signalAll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public PersonRequest poll() {
        lock.writeLock().lock();
        try {
            if (isEmpty() && !isEnd()) {
                condition.await();
            }
            if (isEmpty()) {
                return null;
            }
            return passengersQueue.poll();
        } catch (InterruptedException e) {
            throw new RuntimeException("PassengersQueue poll error!!!");
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void setEnd() {
        lock.writeLock().lock();
        try {
            isEnd = true;
            condition.signalAll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean isEnd() {
        lock.readLock().lock();
        try {
            return isEnd;
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean isEmpty() {
        lock.readLock().lock();
        try {
            return passengersQueue.isEmpty();
        } finally {
            lock.readLock().unlock();
        }
    }
}
