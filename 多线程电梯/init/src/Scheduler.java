import com.oocourse.elevator1.PersonRequest;

import java.util.HashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class Scheduler extends Thread {
    private final PassengersQueue passengersQueue;
    private final HashMap<Integer, ProcessingQueue> queueMap;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public Scheduler(PassengersQueue passengersQueue,
                     HashMap<Integer, ProcessingQueue> queueMap) {
        this.passengersQueue = passengersQueue;
        this.queueMap = queueMap;
    }

    private void dispatch(PersonRequest passenger) {
        lock.writeLock().lock();
        try {
            int elevatorId = passenger.getElevatorId();
            queueMap.get(elevatorId).sort(passenger);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private boolean isAllProcessingQueuesEmpty() {
        lock.readLock().lock();
        try {
            return queueMap.values().stream().allMatch(ProcessingQueue::isEmpty);
        } finally {
          lock.readLock().unlock();
        }
    }

    @Override
    public void run() {
        while (true) {
            if (passengersQueue.isEnd() && passengersQueue.isEmpty() && isAllProcessingQueuesEmpty()) {
                for (ProcessingQueue passengers : queueMap.values()) {
                    passengers.setEnd();
                }
                break;
            }
            PersonRequest passenger = passengersQueue.poll();
            if (passenger != null) {
                dispatch(passenger);
            } else {
                try {
                    Thread.sleep(1); // 添加休眠避免高频空转
                } catch (InterruptedException e) {
                    throw new RuntimeException("Scheduler error!!!");
                }
            }
        }
    }
}

