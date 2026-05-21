import com.oocourse.elevator3.TimableOutput;

import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;

class Main {
    private static final AtomicInteger number = new AtomicInteger(0);

    public static void main(String[] args) {
        TimableOutput.initStartTimestamp();

        PassengersQueue passengersQueue = new PassengersQueue();
        HashMap<Integer, ProcessingQueue> queueMap = new HashMap<>();
        Scheduler scheduler = new Scheduler(passengersQueue, queueMap);
        scheduler.start();

        Elevator[] elevator = new Elevator[6];
        for (int i = 0; i < 6; i++) {
            ProcessingQueue processingQueue = new ProcessingQueue(i + 1);
            queueMap.put(i + 1, processingQueue);
            elevator[i] = new Elevator(i + 1, processingQueue, passengersQueue, elevator);
            elevator[i].start();
        }

        InputThread inputThread = new InputThread(passengersQueue);
        inputThread.start();
    }

    public static int getNumber() {
        return number.get();
    }

    public static void addNumber() {
        number.incrementAndGet();
    }

    public static void subNumber() {
        number.decrementAndGet();
    }
}
