import com.oocourse.elevator2.PersonRequest;
import com.oocourse.elevator2.ScheRequest;
import com.oocourse.elevator2.TimableOutput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class Elevator extends Thread {

    public enum State { IDLE, MOVING_UP, MOVING_DOWN, SCHE }

    private final int id;
    private final ProcessingQueue processingQueue;
    private final PassengersQueue passengersQueue;
    private final PriorityQueue<PersonRequest> inElevator;

    private int nowFloor = 0;  //1楼
    private int targetFloor = 0;
    private State state = State.IDLE;  //空闲状态

    private double scheSpeed = 0.4; // 默认速度

    public Elevator(int id, ProcessingQueue processingQueue, PassengersQueue passengersQueue) {
        this.id = id;
        this.processingQueue = processingQueue;
        this.passengersQueue = passengersQueue;
        this.inElevator = new PriorityQueue<>(Comparator.comparingInt(PersonRequest::getPriority));

        this.processingQueue.setElevatorState(State.IDLE);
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

    private void direction() {
        int farthest = processingQueue.getFarthest(nowFloor, state);
        int inElevatorFarthest = getElevetorFarthest();
        targetFloor = Math.abs(farthest - nowFloor) > Math.abs(inElevatorFarthest - nowFloor) ?
            farthest : inElevatorFarthest;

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
                    < processingQueue.getMaxPriorityInQueue(nowFloor,state)) {
                if (!hasIn && !hasOutArrive && !hasOutPriority) {
                    TimableOutput.println(String.format("OPEN-%s-%d",
                        transformFloor(nowFloor), id));
                }
                hasOutPriority = true;
                exitPassengersPriority();
            }
        }

        if (hasIn || hasOutArrive || hasOutPriority) {
            processingQueue.setNowLoad(inElevator.size());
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
            if (transformFloor(passenger.getToFloor()) == nowFloor) {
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

    private void exitPassengersOther() {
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
        } else if (state == State.MOVING_UP) {
            nowFloor++;
        } else if (state == State.MOVING_DOWN) {
            nowFloor--;
        } else if (state == State.SCHE) {
            nowFloor += (targetFloor > nowFloor) ? 1 : -1;
        }
        processingQueue.setNowFloor(nowFloor);
        try {
            sleep((long) (1000 * scheSpeed));
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        TimableOutput.println(String.format("ARRIVE-%s-%d", transformFloor(nowFloor), id));
    }

    private void handleScheRequest(ScheRequest scheRequest) {
        this.scheSpeed = scheRequest.getSpeed();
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
            scheSpeed = 0.4;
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
            move();
        }
    }

    private void openDoorForSche() {
        TimableOutput.println(String.format("OPEN-%s-%d", transformFloor(nowFloor), id));
        // 处理下客
        exitPassengersArrive();
        exitPassengersOther();
        try {
            sleep(1000); // T_stop时间
        } catch (InterruptedException e) {
            throw new RuntimeException("OpenDoor error!!!");
        }
    }

    private void closeDoorAfterSche() {
        TimableOutput.println(String.format("CLOSE-%s-%d", transformFloor(nowFloor), id));
    }

    @Override
    public void run() {
        while (true) {
            ScheRequest scheRequest;
            if ((scheRequest = processingQueue.pollSche()) != null) {
                handleScheRequest(scheRequest);
                executeScheMovement();
            }
            if (processingQueue.isEmpty() && inElevator.isEmpty() && !processingQueue.isEnd()) {
                processingQueue.waitNext();
            }
            if (processingQueue.isEnd() && inElevator.isEmpty() && processingQueue.isEmpty()) {
                break;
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
