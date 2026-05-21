import com.oocourse.elevator3.PersonRequest;
import com.oocourse.elevator3.ScheRequest;
import com.oocourse.elevator3.UpdateRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

public class Scheduler extends Thread {
    private final PassengersQueue passengersQueue;
    private final HashMap<Integer, ProcessingQueue> queueMap;

    public Scheduler(PassengersQueue passengersQueue,
        HashMap<Integer, ProcessingQueue> queueMap) {
        this.passengersQueue = passengersQueue;
        this.queueMap = queueMap;
    }

    private void dispatch(PersonRequest passenger) {
        while (true) {
            List<Integer> availableElevators = new ArrayList<>();
            for (int i = 1; i <= 6; i++) {
                ProcessingQueue pq = queueMap.get(i);
                if (pq.canAssign(passenger)) {
                    availableElevators.add(i);
                }
            }

            if (!availableElevators.isEmpty()) {
                int elevatorId =
                    availableElevators.get(new Random().nextInt(availableElevators.size()));
                //elevatorId = new Random().nextInt(2) + 1;
                ProcessingQueue pq = queueMap.get(elevatorId);
                if (pq.canAssign(passenger)) {
                    pq.getLock().writeLock().lock();
                    try {
                        pq.sort(passenger);
                        break;
                    } finally {
                        pq.getLock().writeLock().unlock();
                    }
                }
            } else {
                try {
                    Thread.sleep(10); // 等待后重试
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void dispatchSche(ScheRequest scheRequest) {
        int elevatorId = scheRequest.getElevatorId();
        ProcessingQueue pq = queueMap.get(elevatorId);
        pq.getLock().writeLock().lock();
        try {
            pq.sortSche(scheRequest);
        } finally {
            pq.getLock().writeLock().unlock();
        }
    }

    private void dispatchUpdate(UpdateRequest updateRequest) {
        int elevatorAId = updateRequest.getElevatorAId();
        int elevatorBId = updateRequest.getElevatorBId();

        ProcessingQueue pqA = queueMap.get(elevatorAId);
        ProcessingQueue pqB = queueMap.get(elevatorBId);

        pqA.getLock().writeLock().lock();
        try {
            pqA.sortUpdate(updateRequest);
        } finally {
            pqA.getLock().writeLock().unlock();
        }

        pqB.getLock().writeLock().lock();
        try {
            pqB.sortUpdate(updateRequest);
        } finally {
            pqB.getLock().writeLock().unlock();
        }
    }

    @Override
    public void run() {
        while (true) {
            ScheRequest scheRequest;
            while ((scheRequest = passengersQueue.pollSche()) != null) {
                dispatchSche(scheRequest);
            }

            UpdateRequest updateRequest;
            while ((updateRequest = passengersQueue.pollUpdate()) != null) {
                dispatchUpdate(updateRequest);
            }

            if (passengersQueue.isEnd() && passengersQueue.isEmpty() && Main.getNumber() == 0) {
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

