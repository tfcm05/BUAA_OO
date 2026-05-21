import com.oocourse.elevator3.PersonRequest;
import com.oocourse.elevator3.ScheRequest;
import com.oocourse.elevator3.TimableOutput;
import com.oocourse.elevator3.UpdateRequest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

public class Elevator extends Thread {

    public enum State { IDLE, MOVING_UP, MOVING_DOWN, SCHE, READY }

    private final int id;

    private final ProcessingQueue processingQueue;
    private final PassengersQueue passengersQueue;

    private final PriorityQueue<PersonRequest> inElevator;

    private int nowFloor = 0;  //默认1楼
    private int targetFloor = 0;
    private State state = State.IDLE;  //默认空闲状态

    private double speed = 0.4; // 默认速度
    private int maxFloor = 6;  //默认最高层
    private int minFloor = -4;  //默认最低层
    private int boundary; // 当前电梯所属的分隔层

    private Elevator pairedElevator = null;
    //为每个分隔层维护占用状态（Key: key，Value: 占用电梯ID）
    private static final ConcurrentHashMap<String, Integer> occupiedBoundaries =
        new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Object> boundaryLocks =
        new ConcurrentHashMap<>();
    private String key;

    private final Elevator[] elevators;

    public Elevator(int id, ProcessingQueue processingQueue,
        PassengersQueue passengersQueue, Elevator[] elevators) {
        this.id = id;
        this.processingQueue = processingQueue;
        this.passengersQueue = passengersQueue;
        this.inElevator = new PriorityQueue<>(Comparator.comparingInt(PersonRequest::getPriority));

        this.elevators = elevators;
    }

    private int getElevetorFarthest() {
        int farthest = nowFloor;
        int temp = 0;
        for (PersonRequest passenger : inElevator) {
            int toFloor = transformFloor(passenger.getToFloor());
            if (Math.abs(toFloor - nowFloor) > temp) {
                temp = Math.abs(toFloor - nowFloor);
                farthest = toFloor;
            }
        }

        return farthest;
    }

    private synchronized void direction() {
        int farthest = processingQueue.getFarthest(nowFloor, state);
        int inElevatorFarthest = getElevetorFarthest();
        targetFloor = Math.abs(farthest - nowFloor) > Math.abs(inElevatorFarthest - nowFloor) ?
            farthest : inElevatorFarthest;

        targetFloor = Math.min(targetFloor, maxFloor);
        targetFloor = Math.max(targetFloor, minFloor);

        if (targetFloor > nowFloor) {
            state = State.MOVING_UP;
        } else if (targetFloor < nowFloor) {
            state = State.MOVING_DOWN;
        } else {
            state = State.IDLE;
        }

        processingQueue.setElevatorState(state);
    }

    private void enterElevator(PersonRequest passenger) {
        inElevator.add(passenger);
        TimableOutput.println(String.format("IN-%d-%s-%d",
            passenger.getPersonId(), transformFloor(nowFloor), id));
    }

    private void openDoor() {
        boolean hasOutArrive = peek();
        if (hasOutArrive) {
            TimableOutput.println(String.format("OPEN-%s-%d", transformFloor(nowFloor), id));
            exitPassengersArrive();
        }
        boolean hasIn = processingQueue.hasRequest(nowFloor, state) && inElevator.size() < 6;
        if (hasIn && !hasOutArrive) {
            TimableOutput.println(String.format("OPEN-%s-%d", transformFloor(nowFloor), id));
            loadPassengers();
        } else if (hasIn) {
            loadPassengers();
        }
        boolean hasOutPriority = false;
        if (inElevator.size() == 6) {
            while (inElevator.peek() != null && inElevator.peek().getPriority()
                    < processingQueue.getMaxPriorityInQueue(nowFloor, state)) {
                if (!hasIn && !hasOutArrive && !hasOutPriority) {
                    TimableOutput.println(String.format("OPEN-%s-%d",
                        transformFloor(nowFloor), id));
                }
                hasOutPriority = true;
                exitPassengersPriority();
            }
        }


        if (hasIn || hasOutArrive || hasOutPriority) {
            closeDoor();
        }
    }

    private void closeDoor() {
        try {
            sleep(400);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        TimableOutput.println(String.format("CLOSE-%s-%d", transformFloor(nowFloor), id));
    }

    private boolean peek() {
        for (PersonRequest passenger : inElevator) {
            boolean max = transformFloor(passenger.getToFloor()) > maxFloor && nowFloor == maxFloor;
            boolean min = transformFloor(passenger.getToFloor()) < minFloor && nowFloor == minFloor;
            boolean outOfRange = max | min;
            if (transformFloor(passenger.getToFloor()) == nowFloor || outOfRange) {
                return true;
            }
        }
        return false;
    }

    private void exitPassengersArrive() {
        List<PersonRequest> toRemove = new ArrayList<>();
        for (PersonRequest passenger : inElevator) {
            if (transformFloor(passenger.getToFloor()) == nowFloor) {
                TimableOutput.println(String.format("OUT-S-%d-%s-%d",
                    passenger.getPersonId(), transformFloor(nowFloor), id));
                toRemove.add(passenger);
                Main.subNumber();
            }
            if (transformFloor(passenger.getToFloor()) > maxFloor && nowFloor == maxFloor) {
                TimableOutput.println(String.format("OUT-F-%d-%s-%d",
                    passenger.getPersonId(), transformFloor(nowFloor), id));
                PersonRequest temp = new PersonRequest(transformFloor(nowFloor),
                    passenger.getToFloor(), passenger.getPersonId(),passenger.getPriority());
                passengersQueue.wait(temp);
                toRemove.add(passenger);
            }
            if (transformFloor(passenger.getToFloor()) < minFloor && nowFloor == minFloor) {
                TimableOutput.println(String.format("OUT-F-%d-%s-%d",
                    passenger.getPersonId(), transformFloor(nowFloor), id));
                PersonRequest temp = new PersonRequest(transformFloor(nowFloor),
                    passenger.getToFloor(), passenger.getPersonId(),passenger.getPriority());
                passengersQueue.wait(temp);
                toRemove.add(passenger);
            }
        }
        inElevator.removeAll(toRemove);
    }

    private void exitPassengersPriority() {
        PersonRequest passenger = inElevator.poll();
        TimableOutput.println(String.format("OUT-F-%d-%s-%d",
            passenger.getPersonId(), transformFloor(nowFloor), id));
        PersonRequest temp = new PersonRequest(transformFloor(nowFloor),passenger.getToFloor(),
            passenger.getPersonId(),passenger.getPriority());
        passengersQueue.wait(temp);
        enterElevator(processingQueue.poll(nowFloor,state));
    }

    private void exitPassengersRemaining() {
        while (!inElevator.isEmpty()) {
            PersonRequest passenger = inElevator.poll();
            TimableOutput.println(String.format("OUT-F-%d-%s-%d",
                passenger.getPersonId(), transformFloor(nowFloor), id));
            PersonRequest temp = new PersonRequest(transformFloor(nowFloor),
                passenger.getToFloor(), passenger.getPersonId(), passenger.getPriority());
            passengersQueue.wait(temp);
        }
    }

    private void loadPassengers() {
        while (inElevator.size() < 6) {
            PersonRequest passenger = processingQueue.poll(nowFloor, state);
            if (passenger == null) {
                return;
            }
            enterElevator(passenger);
        }
    }

    private void move() {
        if (state == State.IDLE) {
            return;
        }
        int nextFloor = getNextFloor();
        if (nextFloor == Integer.MIN_VALUE) { return; }
        // 检查下一层是否为当前电梯的分隔层
        if (pairedElevator != null) {
            if (nextFloor == boundary) {
                Object lock = boundaryLocks.computeIfAbsent(key, k -> new Object());
                synchronized (lock) {
                    Integer occupiedBy = occupiedBoundaries.get(key);
                    // 分隔层已被其他电梯占用
                    if (occupiedBy != null && occupiedBy == pairedElevator.id) {
                        if (pairedElevator.getState() != Thread.State.WAITING) {
                            try {
                                lock.wait(5000);
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                        }
                        try {
                            sleep(1);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        if (pairedElevator.getState() == Thread.State.WAITING) {
                            pairedElevator.avoid();
                        }
                    }
                    occupiedBoundaries.put(key, this.id);// 标记分隔层为当前电梯占用
                }
            }
        }
        nowFloor = nextFloor;
        arrive();// 执行移动
        // 更新占用状态
        if (pairedElevator != null) {
            if (nowFloor != boundary) {
                Object lock = boundaryLocks.computeIfAbsent(key, k -> new Object());
                synchronized (lock) {
                    Integer occupiedBy = occupiedBoundaries.get(key);
                    if (occupiedBy != null && occupiedBy == this.id) {
                        occupiedBoundaries.remove(key);
                        lock.notify();
                    }
                }
            }
        }
    }

    private void arrive() {
        try {
            sleep((long) (1000 * speed));
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        TimableOutput.println(String.format("ARRIVE-%s-%d", transformFloor(nowFloor), id));
    }

    private int getNextFloor() {
        int nextFloor = nowFloor;
        switch (state) {
            case MOVING_UP: nextFloor++;
            break;
            case MOVING_DOWN: nextFloor--;
            break;
            default: return Integer.MIN_VALUE;
        }
        return nextFloor;
    }

    private synchronized void avoid() {
        if (boundary == maxFloor) {
            nowFloor--;
        } else if (boundary == minFloor) {
            nowFloor++;
        } else {
            return;
        }
        try {
            sleep((long) (1000 * speed));
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        TimableOutput.println(String.format("ARRIVE-%s-%d", transformFloor(nowFloor), id));

        Object lock = boundaryLocks.computeIfAbsent(key, k -> new Object());
        synchronized (lock) {
            occupiedBoundaries.remove(key);
        }
    }

    private void handleScheRequest(ScheRequest scheRequest) {

        this.speed = scheRequest.getSpeed();
        this.targetFloor = transformFloor(scheRequest.getToFloor());
        this.state = State.SCHE;
        processingQueue.setElevatorState(state);
    }

    private void executeScheMovement() {
        // 确保门已关闭
        if (state == State.SCHE) {
            TimableOutput.println(String.format("SCHE-BEGIN-%d", id));
            cancelAllPassengers();
            moveToTargetFloor();
            openDoorForSche();
            closeDoorAfterSche();
            speed = 0.4;
            state = State.IDLE;
            processingQueue.setElevatorState(state);
            TimableOutput.println(String.format("SCHE-END-%d", id));
        }
    }

    private void cancelAllPassengers() {
        passengersQueue.waitAll(processingQueue.cancelAllPassengers());
    }

    private void moveToTargetFloor() {
        while (nowFloor != targetFloor) {
            nowFloor += (targetFloor > nowFloor) ? 1 : -1;
            try {
                sleep((long) (1000 * speed));
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            TimableOutput.println(String.format("ARRIVE-%s-%d", transformFloor(nowFloor), id));
        }
    }

    private void openDoorForSche() {
        TimableOutput.println(String.format("OPEN-%s-%d", transformFloor(nowFloor), id));
        // 处理下客
        exitPassengersArrive();
        exitPassengersRemaining();
        try {
            sleep(1000); // T_stop时间
        } catch (InterruptedException e) {
            throw new RuntimeException("OpenDoor error!!!");
        }
    }

    private void closeDoorAfterSche() {
        TimableOutput.println(String.format("CLOSE-%s-%d", transformFloor(nowFloor), id));
    }

    private void setRange(int maxFloor, int minFloor) {
        this.maxFloor = maxFloor;
        this.minFloor = minFloor;
        processingQueue.setRange(maxFloor,minFloor);
    }

    private void handleUpdateRequest(UpdateRequest updateRequest) {
        executeUpdate();
        int elevatorAId = updateRequest.getElevatorAId();
        int elevatorBId = updateRequest.getElevatorBId();
        boundary = transformFloor(updateRequest.getTransferFloor());
        key = Integer.toString(elevatorAId) + Integer.toString(elevatorBId);
        if (id == elevatorAId) {
            setRange(6, boundary);
            nowFloor = boundary + 1;
            pairedElevator = elevators[elevatorBId - 1];
        } else if (id == elevatorBId) {
            setRange(boundary, -4);
            nowFloor = boundary - 1;
            pairedElevator = elevators[elevatorAId - 1];
        }
        speed = 0.2;
        Object lock = boundaryLocks.computeIfAbsent(key, k -> new Object());
        synchronized (lock) {
            state = State.READY;
            processingQueue.setElevatorState(state);
            if (pairedElevator.state == State.READY) {
                TimableOutput.println(
                    String.format("UPDATE-BEGIN-%d-%d", elevatorAId, elevatorBId)
                );
                cancelAllPassengers();
                pairedElevator.cancelAllPassengers();
                try {
                    sleep(1000); // 等待1秒
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                TimableOutput.println(
                    String.format("UPDATE-END-%d-%d", elevatorAId, elevatorBId)
                );
                // 恢复状态
                state = State.IDLE;
                pairedElevator.state = State.IDLE;
                processingQueue.setElevatorState(state);
                pairedElevator.processingQueue.setElevatorState(pairedElevator.state);
                lock.notify();
            } else {
                try {
                    lock.wait();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    private void executeUpdate() {
        if (!inElevator.isEmpty()) {
            openDoorForUpdate();
            closeDoorAfterUpdate();
        }
    }

    private void openDoorForUpdate() {
        TimableOutput.println(String.format("OPEN-%s-%d", transformFloor(nowFloor), id));
        // 处理下客
        exitPassengersArrive();
        exitPassengersRemaining();
        try {
            sleep(400); // T_stop时间
        } catch (InterruptedException e) {
            throw new RuntimeException("OpenDoor error!!!");
        }
    }

    private void closeDoorAfterUpdate() {
        TimableOutput.println(String.format("CLOSE-%s-%d", transformFloor(nowFloor), id));
    }

    @Override
    public void run() {
        while (true) {
            if (processingQueue.isEmpty() && inElevator.isEmpty() && !processingQueue.isEnd()) {
                if (pairedElevator != null) {
                    Object lock = boundaryLocks.computeIfAbsent(key, k -> new Object());
                    synchronized (lock) {
                        Integer occupiedBy = occupiedBoundaries.get(key);
                        if (occupiedBy != null && occupiedBy == this.id) {
                            lock.notify();
                        }
                    }
                }
                processingQueue.waitNext();
            }

            if (processingQueue.isEnd() && inElevator.isEmpty() && processingQueue.isEmpty()) {
                break;
            }

            ScheRequest scheRequest;
            if ((scheRequest = processingQueue.pollSche()) != null) {
                handleScheRequest(scheRequest);
                executeScheMovement();
            }

            UpdateRequest updateRequest;
            if ((updateRequest = processingQueue.pollUpdate()) != null) {
                handleUpdateRequest(updateRequest);
            }

            direction();
            //出入电梯
            openDoor();
            //移动一层
            move();
        }
    }

    private int transformFloor(String floor) {
        switch (floor.charAt(0)) {
            case 'F': return Integer.parseInt(floor.substring(1)) - 1;
            case 'B': return -1 * Integer.parseInt(floor.substring(1));
            default: throw new RuntimeException("transformFloor error!!!");
        }
    }

    private String transformFloor(int floor) {
        StringBuilder sb = new StringBuilder();
        if (floor >= 0) {
            sb.append('F');
            sb.append(floor + 1);
        } else {
            sb.append('B');
            sb.append(-1 * floor);
        }
        return sb.toString();
    }
}
