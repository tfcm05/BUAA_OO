import com.oocourse.elevator2.TimableOutput;

import java.util.HashMap;

class Main {
    private static int number = 0;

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
            elevator[i] = new Elevator(i + 1, processingQueue, passengersQueue);
            elevator[i].start();
        }

        InputThread inputThread = new InputThread(passengersQueue);
        inputThread.start();
    }

    public static int getNumber() {
        return number;
    }

    public static void addNumber() {
        number++;
    }

    public static void subNumber() {
        number--;
    }
}
