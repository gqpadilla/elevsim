package elevatorsim;

// Prints status table every 5 seconds so all elevators can be watched at the same time
public class StatusPrinter implements Runnable{
    private Simulation sim;
    private volatile boolean running = true; // volatile so stopRunning() in Main is seen by the thread

    public StatusPrinter(Simulation sim) {
        this.sim = sim;
    }

    @Override
    public void run() {
        try {
            while (running) {
                Thread.sleep(5000); // 5000 ms = 5 secs, interval asked for
                if (running) {
                    sim.printStatus(); // each elevator is read through its synchronized getStatusLine()
                }
            }
        } catch (InterruptedException e) {
            // stopRunning() interrupts sleep so leave the loop
        }
    }

    // Called from Main when simulation is finished so daemon thread does not keep printing in menu.
    public void stopRunning() {
        running = false;
    }
}
