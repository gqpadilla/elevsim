package elevatorsim;

import  java.util.ArrayList;

public class CsvFeeder implements Runnable{
    private final ArrayList<Request> requests;
    private final RequestQueue queue;
    public volatile boolean finished = false; // read by main thread to check if feeder is complete

    public CsvFeeder (ArrayList<Request> requests, RequestQueue queue){
        this.requests = requests;
        this.queue = queue;
    }

    @Override
    public void run() {
        int sentCount = 0; // track requests added to queue (for end log)
        long startMS = System.currentTimeMillis(); // base timestamp for scaled csv request time

        // ref: https://www.geeksforgeeks.org/java/thread-sleep-method-in-java-with-examples/
        // idea: loop sleep until tagetTimeMS so it waits for the right time even if it wakes up early
        try {
            for (Request req : requests) {
                long targetOffsetMS = (long) (req.getTime() * 1000.0 / Config.TIME_SCALE); // secs to millisecs
                long targetTimeMS = startMS + targetOffsetMS;

                while (true) {
                    long remainingMS = targetTimeMS - System.currentTimeMillis();
                    if (remainingMS <= 0) { // target release time reached / passed
                        break;
                    }

                    Thread.sleep(remainingMS);
                }

                queue.add(req);
                sentCount++;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();; // preserve interrupt flag before loop exit
            SimLogger.log("CsvFeeder interrupted after sending " + sentCount + " requests");
        } finally {
            finished = true; // mark finished on normal or interrupt ends
            SimLogger.log("CsvFeeder finished after sending " + sentCount + " requests");
        }
    }
}
