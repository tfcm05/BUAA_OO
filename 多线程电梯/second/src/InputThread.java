import com.oocourse.elevator2.ElevatorInput;
import com.oocourse.elevator2.PersonRequest;
import com.oocourse.elevator2.Request;
import com.oocourse.elevator2.ScheRequest;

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
                    Main.addNumber();
                } else if (request instanceof ScheRequest) {
                    ScheRequest scheRequest = (ScheRequest) request;
                    passengersQueue.waitSche(scheRequest);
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
