package elevatorsim;

// One shared pause switch for the demo. Elevators and random traffic call waitWhilePaused() each loop.
// ref: https://www.geeksforgeeks.org/java/inter-thread-communication-java/
// idea: paused threads wait() on the class lock, setPaused(false) wakes them all with notifyAll()
public class PauseGate {

    private static boolean paused = false;  // only read/changed under the class lock

    public static synchronized void setPaused(boolean value) {
        paused = value;
        PauseGate.class.notifyAll();    // wake everyone waiting so they re-check
    }

    public static synchronized boolean isPaused() {
        return paused;
    }

    // Blocks while paused. while, not if: re-check after waking up
    public static synchronized void waitWhilePaused() throws InterruptedException {
        while (paused) {
            PauseGate.class.wait();
        }
    }

    // private so nobody can do "new PauseGate()", this class only has static methods
    private PauseGate() {
    }
}
