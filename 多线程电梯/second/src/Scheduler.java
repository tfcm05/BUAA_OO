import com.oocourse.elevator2.PersonRequest;
import com.oocourse.elevator2.ScheRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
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

    private void dispatch(PersonRequest passenger) {
        while (true) {
            List<Integer> availableElevators = new ArrayList<>();
            for (int i = 1; i <= 6; i++) {
                ProcessingQueue pq = queueMap.get(i);
                if (pq.getElevatorState() != Elevator.State.SCHE) {
                    availableElevators.add(i);
                }
            }

            if (!availableElevators.isEmpty()) {
                int elevatorId =
                        availableElevators.get(new Random().nextInt(availableElevators.size()));
                ProcessingQueue pq = queueMap.get(elevatorId);
                if (pq.getElevatorState() != Elevator.State.SCHE) {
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

    private int evaluateElevator(ProcessingQueue pq, PersonRequest passenger) {
        int score = 0;
        int requestFrom = transformFloor(passenger.getFromFloor());
        int requestTo = transformFloor(passenger.getToFloor());
        Elevator.State state = pq.getElevatorState();
        int elevatorFloor = pq.getNowFloor();
        int load = pq.getNowLoad();

        // 1. 方向适配性（优化运行时间 & 耗电）
        if (state == Elevator.State.MOVING_UP) {
            if (requestFrom >= elevatorFloor && requestTo > requestFrom) {
                score += 60;  // 方向一致且顺路（权重提升）
            } else if (requestFrom >= elevatorFloor) {
                score += 30; // 方向一致但逆路（部分加分）
            }
        } else if (state == Elevator.State.MOVING_DOWN) {
            if (requestFrom <= elevatorFloor && requestTo < requestFrom) {
                score += 60;
            } else if (requestFrom <= elevatorFloor) {
                score += 30;
            }
        } else if (state == Elevator.State.IDLE) {
            score += 40; // 空闲电梯更高基础分（鼓励快速响应）
        }

        // 2. 距离评分（优化平均完成时间）
        int distance = Math.abs(elevatorFloor - requestFrom);
        score += (10 - distance) * 4; // 每近1层+4分（总权重40分）

        // 3. 负载评分（均衡负载 & 减少停靠次数）
        score += (6 - load) * 6; // 每少1人+6分（总权重36分）
        if (load >= 5) {
            score -= 20; // 过载惩罚（避免分配）
        }

        return score;
    }

    @Override
    public void run() {
        while (true) {
            ScheRequest scheRequest;
            while ((scheRequest = passengersQueue.pollSche()) != null) {
                dispatchSche(scheRequest);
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

    private int transformFloor(String floor) {
        switch (floor.charAt(0)) {
            case 'F': return Integer.parseInt(floor.substring(1)) - 1;
            case 'B': return -1 * Integer.parseInt(floor.substring(1));
            default: throw new RuntimeException("transformFloor error!!!");
        }
    }

}

