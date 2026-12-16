package elevatorsim;

public class Simulation {
    private Building building;
    private RequestQueue queue;
    private Dispatcher dispatcher;
    private Thread dispatcherThread;

    public Simulation () {
        queue = new RequestQueue();
        building = new Building(queue);
        dispatcher = new Dispatcher(building, queue);
        dispatcherThread = new Thread(dispatcher, "Dispatcher");
    }

    public void start() {
        SimLogger.start(); // times in log start here at 0.0s
        building.startAll();
        dispatcherThread.start();
    }

    public void stop() throws InterruptedException{
        queue.close();
        dispatcherThread.join();

        while (!building.allIdle()) {
            Thread.sleep(500); // arbitrary, same ms as end check
        }

        building.stopAll();
        SimLogger.close(); // close log file after all elevator threads stop
    }

    // Prints all elevators + number of requests still waiting in queue
    public void  printStatus() {
        System.out.println("----- STATUS -----");
        for (Elevator e: building.getElevators()) {
            System.out.println(e.getStatusLine());
        }
        System.out.println("Waiting in queue: " + queue.size());
        System.out.println("------------------");
    }

    public void addRequest(Request r) {
        queue.add(r);
    }

    public Building getBuilding() {
        return building;
    }

    public RequestQueue getQueue() {
        return queue;
    }

    public boolean isDone (boolean inputFinished) {
        return inputFinished && queue.size() == 0 && building.allIdle();
    }
}
