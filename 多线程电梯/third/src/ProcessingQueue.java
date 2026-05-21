import com.oocourse.elevator3.PersonRequest;
import com.oocourse.elevator3.ScheRequest;
import com.oocourse.elevator3.TimableOutput;
import com.oocourse.elevator3.UpdateRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ProcessingQueue {
    private final int elevatorId;

    private final Map<Integer, PriorityQueue<PersonRequest>> upMap = new ConcurrentHashMap<>();
    private final Map<Integer, PriorityQueue<PersonRequest>> downMap = new ConcurrentHashMap<>();
    private int passengerSize = 0;

    private final List<ScheRequest> scheRequestsQueue = new ArrayList<>();

    private UpdateRequest updateRequest = null;

    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final Condition condition = lock.writeLock().newCondition();
    private boolean isEnd = false;

    private Elevator.State elevatorState = Elevator.State.IDLE;
    private int maxFloor = 6;
    private int minFloor = -4;

    public ProcessingQueue(int elevatorId) {
        this.elevatorId = elevatorId;
    }

    public void setElevatorState(Elevator.State state) {
        lock.writeLock().lock();
        try {
            this.elevatorState = state;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void setRange(int maxFloor, int minFloor) {
        lock.writeLock().lock();
        try {
            this.maxFloor = maxFloor;
            this.minFloor = minFloor;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Elevator.State getElevatorState() {
        return elevatorState;
    }

    public int getMaxFloor() {
        return maxFloor;
    }

    public int getMinFloor() {
        return minFloor;
    }

    public boolean canAssign(PersonRequest passenger) {
        lock.readLock().lock();
        try {
            boolean max = transformFloor(passenger.getFromFloor()) < this.getMaxFloor();
            boolean downMax = transformFloor(passenger.getFromFloor()) == this.getMaxFloor()
                && transformFloor(passenger.getToFloor()) < this.getMaxFloor();
            boolean min = transformFloor(passenger.getFromFloor()) > this.getMinFloor();
            boolean upMin = transformFloor(passenger.getFromFloor()) == this.getMinFloor()
                && transformFloor(passenger.getToFloor()) > this.getMinFloor();
            boolean inRange = (max || downMax) && (min || upMin);
            boolean stateRight =
                elevatorState != Elevator.State.SCHE && elevatorState != Elevator.State.READY;
            return stateRight && inRange;
        } finally {
            lock.readLock().unlock();
        }
    }

    public void sort(PersonRequest passenger) {
        lock.writeLock().lock();
        try {
            TimableOutput.println(String.format("RECEIVE-%d-%d",
                passenger.getPersonId(), elevatorId));
            int from = transformFloor(passenger.getFromFloor());
            int to = transformFloor(passenger.getToFloor());
            Map<Integer, PriorityQueue<PersonRequest>> targetMap = (to > from) ? upMap : downMap;
            targetMap.computeIfAbsent(from, k ->
                new PriorityQueue<>((a, b) -> b.getPriority() - a.getPriority())
            ).add(passenger);
            passengerSize++;
            condition.signalAll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public PersonRequest poll(int nowFloor, Elevator.State state) {
        Map<Integer, PriorityQueue<PersonRequest>> targetMap =
            (state == Elevator.State.MOVING_UP) ? upMap : downMap;
        PriorityQueue<PersonRequest> queue = targetMap.get(nowFloor);
        lock.writeLock().lock();
        try {
            PersonRequest passenger = (queue != null) ? queue.poll() : null;
            if (passenger != null) {
                passengerSize--;
            }
            return passenger;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void sortSche(ScheRequest scheRequest) {
        lock.writeLock().lock();
        try {
            scheRequestsQueue.add(scheRequest);
            condition.signalAll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public ScheRequest pollSche() {
        lock.writeLock().lock();
        try {
            if (scheRequestsQueue.isEmpty()) {
                return null;
            }
            return scheRequestsQueue.remove(0);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void sortUpdate(UpdateRequest updateRequest) {
        lock.writeLock().lock();
        try {
            this.updateRequest = updateRequest;
            condition.signalAll();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public UpdateRequest pollUpdate() {
        lock.writeLock().lock();
        try {
            UpdateRequest result = null;
            if (updateRequest != null) {
                result = updateRequest;
                updateRequest = null;
            }
            return result;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public PriorityQueue<PersonRequest> cancelAllPassengers() {
        PriorityQueue<PersonRequest> result =
            new PriorityQueue<>((a, b) -> b.getPriority() - a.getPriority());
        for (PriorityQueue<PersonRequest> upQueue : upMap.values()) {
            result.addAll(upQueue);
            upQueue.clear();
        }
        for (PriorityQueue<PersonRequest> downQueue : downMap.values()) {
            result.addAll(downQueue);
            downQueue.clear();
        }
        passengerSize = 0;
        return result;
    }

    public int getFarthest(int nowFloor, Elevator.State state) {
        lock.readLock().lock();
        try {
            switch (state) {
                case MOVING_UP:
                    return findFarthestUp(nowFloor);
                case MOVING_DOWN:
                    return findFarthestDown(nowFloor);
                case IDLE:
                    int upMax = findFarthestUp(nowFloor);
                    int downMin = findFarthestDown(nowFloor);
                    return (Math.abs(upMax - nowFloor) > Math.abs(nowFloor - downMin))
                        ? upMax : downMin;
                default:
                    return nowFloor;
            }
        } finally {
            lock.readLock().unlock();
        }
    }

    private int findFarthestUp(int nowFloor) {
        int maxFloor = nowFloor;
        // 处理上升队列
        for (Map.Entry<Integer, PriorityQueue<PersonRequest>> entry : upMap.entrySet()) {
            if (entry.getKey() >= nowFloor) {
                for (PersonRequest req : entry.getValue()) {
                    int toFloor = transformFloor(req.getToFloor());
                    maxFloor = Math.max(maxFloor, toFloor);
                }
            }
        }
        // 处理下降队列中高于当前楼层的请求
        for (Integer floor : downMap.keySet()) {
            if (floor > nowFloor && !downMap.get(floor).isEmpty()) {
                maxFloor = Math.max(maxFloor, floor);
            }
        }
        return maxFloor;
    }

    private int findFarthestDown(int nowFloor) {
        int minFloor = nowFloor;
        // 处理下降队列
        for (Map.Entry<Integer, PriorityQueue<PersonRequest>> entry : downMap.entrySet()) {
            if (entry.getKey() <= nowFloor) {
                for (PersonRequest req : entry.getValue()) {
                    int toFloor = transformFloor(req.getToFloor());
                    minFloor = Math.min(minFloor, toFloor);
                }
            }
        }
        // 处理上升队列中低于当前楼层的请求
        for (Integer floor : upMap.keySet()) {
            if (floor < nowFloor && !upMap.get(floor).isEmpty()) {
                minFloor = Math.min(minFloor, floor);
            }
        }
        return minFloor;
    }

    public int getMaxPriorityInQueue(int nowFloor, Elevator.State state) {
        lock.readLock().lock();
        try {
            if (state == Elevator.State.IDLE) {
                return 0;
            }
            PriorityQueue<PersonRequest> temp =
                (state == Elevator.State.MOVING_UP) ? upMap.get(nowFloor) : downMap.get(nowFloor);
            return (temp != null && !temp.isEmpty()) ? temp.peek().getPriority() : 0;
        } finally {
            lock.readLock().unlock();
        }
    }

    public void waitNext() {
        lock.writeLock().lock();
        try {
            while (isEmpty() && !isEnd()) {
                try {
                    condition.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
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
            return passengerSize == 0 && scheRequestsQueue.isEmpty() && updateRequest == null;
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean hasRequest(int floor, Elevator.State state) {
        lock.readLock().lock();
        try {
            Map<Integer, PriorityQueue<PersonRequest>> targetMap =
                (state == Elevator.State.MOVING_UP) ? upMap : downMap;
            return targetMap.containsKey(floor) && !targetMap.get(floor).isEmpty();
        } finally {
            lock.readLock().unlock();
        }
    }

    public ReadWriteLock getLock() {
        return lock;
    }

    private int transformFloor(String floor) {
        switch (floor.charAt(0)) {
            case 'F': return Integer.parseInt(floor.substring(1)) - 1;
            case 'B': return -1 * Integer.parseInt(floor.substring(1));
            default: throw new RuntimeException("transformFloor error!!!");
        }
    }
}
