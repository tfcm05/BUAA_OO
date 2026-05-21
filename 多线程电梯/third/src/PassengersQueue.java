import com.oocourse.elevator3.PersonRequest;
import com.oocourse.elevator3.ScheRequest;
import com.oocourse.elevator3.UpdateRequest;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class PassengersQueue {
    private final PriorityQueue<PersonRequest> passengersQueue =
        new PriorityQueue<>((a, b) -> b.getPriority() - a.getPriority());
    private final PriorityQueue<ScheRequest> schesQueue =
        new PriorityQueue<>(Comparator.comparingInt(ScheRequest::getElevatorId));
    private final PriorityQueue<UpdateRequest> updatesQueue =
        new PriorityQueue<>(Comparator.comparingInt(UpdateRequest::getElevatorAId));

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

    public void waitAll(PriorityQueue<PersonRequest> passengers) {
        lock.writeLock().lock();
        try {
            passengersQueue.addAll(passengers);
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
            return passengersQueue.poll();
        } catch (InterruptedException e) {
            throw new RuntimeException("PassengersQueue poll error!!!");
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void waitSche(ScheRequest scheRequest) {
        lock.writeLock().lock();
        try {
            schesQueue.add(scheRequest);
            condition.signalAll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public ScheRequest pollSche() {
        lock.writeLock().lock();
        try {
            return schesQueue.poll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void waitUpdate(UpdateRequest updateRequest) {
        lock.writeLock().lock();
        try {
            updatesQueue.add(updateRequest);
            condition.signalAll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public UpdateRequest pollUpdate() {
        lock.writeLock().lock();
        try {
            return updatesQueue.poll();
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
