import com.oocourse.elevator1.TimableOutput;

import java.util.HashMap;

class Main {
    public static void main(String[] args) throws Exception {
        TimableOutput.initStartTimestamp();
        PassengersQueue passengersQueue = new PassengersQueue();
        HashMap<Integer, ProcessingQueue> queueMap = new HashMap<>();
        Scheduler scheduler = new Scheduler(passengersQueue, queueMap);
        scheduler.start();

        Elevator[] elevator = new Elevator[6];
        for (int i = 0; i < 6; i++) {
            ProcessingQueue processingQueue = new ProcessingQueue();
            queueMap.put(i + 1, processingQueue);
            elevator[i] = new Elevator(i + 1, processingQueue, passengersQueue);
            elevator[i].start();
        }

        InputThread inputThread = new InputThread(passengersQueue);
        inputThread.start();
    }
}
