package elevatorsim;

// The building holds all the elevators and starts/stops one thread per elevator.
public class Building {

    private Elevator[] elevators = new Elevator[Config.NUM_ELEVATORS];
    private Thread[] threads = new Thread[Config.NUM_ELEVATORS];  // kept so stopAll() can interrupt() and join() them

    // queue: where a full elevator puts back the passengers it couldn't take
    public Building(RequestQueue queue) {
        // ids 1..4 for the elevators, matching the numbers people see on the screen
        for (int i = 0; i < elevators.length; i++) {
            elevators[i] = new Elevator(i + 1);  // array index starts at 0, elevator ids start at 1
            elevators[i].setQueue(queue);
        }
    }

    // id is 1-based, so elevator 1 is at index 0
    public Elevator getElevator(int id) {
        return elevators[id - 1];
    }

    public Elevator[] getElevators() {
        return elevators;
    }

    // Starts one thread per elevator. The thread name shows up in the output, e.g. "Elevator-1".
    // ref: https://www.geeksforgeeks.org/java/java-threads/
    // idea: start() creates a new thread that runs the elevator's run() method at the same time as the others
    public void startAll() {
        for (int i = 0; i < elevators.length; i++) {
            threads[i] = new Thread(elevators[i], "Elevator-" + elevators[i].getId());
            threads[i].start();
        }
    }

    // Stops every elevator thread and waits until all of them have really finished.
    public void stopAll() throws InterruptedException {
        for (Elevator e : elevators) {
            e.stopRunning();
        }
        // ref: https://www.geeksforgeeks.org/java/interrupting-a-thread-in-java/
        // idea: interrupt() wakes a thread up from sleep() so it doesn't wait out the rest of the 500 ms
        for (Thread t : threads) {
            t.interrupt();
        }
        // ref: https://www.geeksforgeeks.org/java/joining-threads-in-java/
        // idea: join() makes main wait here until that thread's run() has ended
        for (Thread t : threads) {
            t.join();
        }
    }

    public boolean allIdle() {
        for (Elevator e : elevators) {
            if (e.getLoad() != 0 || e.hasStops()) { // not idle if active passenger / pending stop
                return false;
            }
        }
        return  true;
    }
}
