import com.oocourse.elevator1.ElevatorInput;
import com.oocourse.elevator1.PersonRequest;
import com.oocourse.elevator1.Request;

import java.io.IOException;

public class InputThread extends Thread {
    private final PassengersQueue passengersQueue;

    public InputThread(PassengersQueue passengersQueue) {
        this.passengersQueue = passengersQueue;
    }

    @Override
    public void run() {
        ElevatorInput elevatorInput = new ElevatorInput(System.in);
        while (true) {
            Request request = elevatorInput.nextRequest();
            if (request == null) {
                passengersQueue.setEnd();
                break;
            } else {
                if (request instanceof PersonRequest) {
                    PersonRequest passenger = (PersonRequest) request;
                    passengersQueue.wait(passenger);
                }
            }
        }
        try {
            elevatorInput.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
