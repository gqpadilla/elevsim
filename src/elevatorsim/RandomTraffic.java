package elevatorsim;

import java.util.Random;

// Makes a random passenger every Config.RANDOM_INTERVAL_MS until stopRunning() is called. Runs on its own thread.
public class RandomTraffic implements Runnable {

    private RequestQueue queue;
    private Random random = new Random();
    private volatile boolean running = true;    // volatile: set by the GUI thread, read by this thread

    public RandomTraffic(RequestQueue queue) {
        this.queue = queue;
    }

    @Override
    public void run() {
        try {
            while (running) {
                PauseGate.waitWhilePaused();    // no new passengers while paused
                Request r = randomRequest();
                SimLogger.log("added " + r);
                queue.add(r);
                Thread.sleep(Config.RANDOM_INTERVAL_MS);
            }
        } catch (InterruptedException e) {
            // interrupted while sleeping, just stop
        }
        SimLogger.log("stopped");
    }

    // ref: https://www.geeksforgeeks.org/java/java-util-random-nextint-java/
    // idea: nextInt(n) gives 0 to n-1, so adding BOTTOM_FLOOR gives a floor from 1 to 50
    private Request randomRequest() {
        int from;
        if (random.nextInt(100) < 40) {     // about 40% start in the lobby, like people arriving at the building
            from = Config.BOTTOM_FLOOR;
        } else {
            from = Config.BOTTOM_FLOOR + random.nextInt(Config.NUM_FLOORS);
        }
        int to = from;
        while (to == from) {    // pick again until it's a different floor
            to = Config.BOTTOM_FLOOR + random.nextInt(Config.NUM_FLOORS);
        }
        return new Request(0, from, to);
    }

    public void stopRunning() {
        running = false;
    }
}
