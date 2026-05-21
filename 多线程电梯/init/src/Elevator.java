import com.oocourse.elevator1.PersonRequest;
import com.oocourse.elevator1.TimableOutput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class Elevator extends Thread {

    public enum State { IDLE, MOVING_UP, MOVING_DOWN ,SCHE }

    private final int id;
    private final ProcessingQueue processingQueue;
    private final PassengersQueue passengersQueue;
    private final PriorityQueue<PersonRequest> inElevator;

    private int nowFloor = 0;  //1楼
    private int targerFloor = 0;
    private State state = State.IDLE;  //空闲状态

    public Elevator(int id, ProcessingQueue processingQueue, PassengersQueue passengersQueue) {
        this.id = id;
        this.processingQueue = processingQueue;
        this.passengersQueue = passengersQueue;
        this.inElevator = new PriorityQueue<>(Comparator.comparingInt(PersonRequest::getPriority));
    }

    private int getElevetorFarthest() {
        int farthest = nowFloor;
        for (PersonRequest passenger : inElevator) {
            if (state == State.MOVING_UP) {
                farthest = Math.max(transformFloor(passenger.getToFloor()), farthest);
            } else if (state == State.MOVING_DOWN) {
                farthest = Math.min(transformFloor(passenger.getToFloor()), farthest);
            }
        }
        return farthest;
    }

    private void direction() {
        int farthest = processingQueue.getFarthest(nowFloor, state);
        int inElevatorFarthest = getElevetorFarthest();
        if (state == State.MOVING_UP) {
            targerFloor = Math.max(targerFloor, farthest);
            targerFloor = Math.max(targerFloor,inElevatorFarthest);
        } else if (state == State.MOVING_DOWN) {
            targerFloor = Math.min(targerFloor, farthest);
            targerFloor = Math.min(targerFloor,inElevatorFarthest);
        } else if (state == State.IDLE) {
            if (inElevator.isEmpty()) {
                targerFloor = farthest;
            } else {
                targerFloor = transformFloor(inElevator.peek().getToFloor());
            }
        }

        if (targerFloor > nowFloor) {
            state = State.MOVING_UP;
        } else if (targerFloor < nowFloor) {
            state = State.MOVING_DOWN;
        } else {
            state = State.IDLE;
        }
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
            while (inElevator.peek() != null && inElevator.peek().getPriority() < processingQueue.getMaxPriorityInQueue(nowFloor,state)) {
                if (!hasIn && !hasOutArrive && !hasOutPriority) {
                    TimableOutput.println(String.format("OPEN-%s-%d", transformFloor(nowFloor), id));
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
                TimableOutput.println(String.format("OUT-%d-%s-%d",
                    passenger.getPersonId(), transformFloor(nowFloor), id));
                toRemove.add(passenger);
            }
        }
        inElevator.removeAll(toRemove);
    }

    private void exitPassengersPriority() {
        PersonRequest passenger = inElevator.poll();
        TimableOutput.println(String.format("OUT-%d-%s-%d",
            passenger.getPersonId(), transformFloor(nowFloor), id));
        PersonRequest temp = new PersonRequest(transformFloor(nowFloor),passenger.getToFloor(),passenger.getPersonId(),passenger.getPriority(),passenger.getElevatorId());
        passengersQueue.wait(temp);
        enterElevator(processingQueue.poll(nowFloor,state));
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
        }
        try {
            sleep(400);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        TimableOutput.println(String.format("ARRIVE-%s-%d", transformFloor(nowFloor), id));
    }

    @Override
    public void run() {
        while (true) {
            while (processingQueue.isEmpty() && inElevator.isEmpty() && !processingQueue.isEnd()) {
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
