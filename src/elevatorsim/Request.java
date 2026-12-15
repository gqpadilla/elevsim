package elevatorsim;

// One passenger call: someone at fromFloor wants to go to toFloor.
public class Request {

    private static int counter = 1; // shared counter for all request-making threads (start at 1 so P1 is first)

    private int id;
    private int time;       // seconds after start, from the CSV (0 for requests typed in by hand)
    private int fromFloor;  // pickup floor
    private int toFloor;    // destination floor

    public Request(int time, int fromFloor, int toFloor) {
        this.id = nextId();     // give every new request its own number
        this.time = time;
        this.fromFloor = fromFloor;
        this.toFloor = toFloor;
    }

    // ref: https://www.geeksforgeeks.org/java/synchronization-in-java/
    // idea: CsvFeeder and ConsoleInput can create requests at the same time so synchronized makes counter++ happen one thread at a time for no duplicate ids
    private static synchronized int nextId() {
        return counter++;
    }

    // UP if the passenger wants a higher floor, otherwise DOWN.
    // (from == to is rejected by isValid, so NONE never comes out of here)
    public Direction getDirection() {
        if (toFloor > fromFloor) {
            return Direction.UP;
        }
        return Direction.DOWN;
    }

    public int getId() {
        return id;
    }

    public int getTime() {
        return time;
    }

    public int getFromFloor() {
        return fromFloor;
    }

    public int getToFloor() {
        return toFloor;
    }

    // A floor is valid if it is between the lobby and the top floor (both included).
    public static boolean isValidFloor(int f) {
        return f >= Config.BOTTOM_FLOOR && f <= Config.NUM_FLOORS;
    }

    // A trip is valid if both floors exist and the passenger actually moves.
    public static boolean isValid(int from, int to) {
        return isValidFloor(from) && isValidFloor(to) && from != to;
    }

    // Short form used in the console, e.g. "P3 (5 -> 32)".
    @Override
    public String toString() {
        return "P" + id + " (" + fromFloor + " -> " + toFloor + ")";
    }
}
