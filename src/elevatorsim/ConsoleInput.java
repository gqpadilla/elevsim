package elevatorsim;

import java.util.Scanner;

// ref: https://www.geeksforgeeks.org/java/scanner-class-in-java/
// idea: read console lines in separate thread so elevators can keep moving while user is typing
public class ConsoleInput implements Runnable {
    private Simulation sim;
    private Scanner scanner; // same Scanner from Main
    private volatile boolean quit = false; // volatile so flag is visible across threads

    public ConsoleInput(Simulation sim, Scanner scanner) {
        this.sim = sim;
        this.scanner = scanner;
    }

    public boolean isQuit() {
        return quit;
    }

    @Override
    public void run() {
        System.out.println("Real-time Mode. Type 'help' for commands.");

        while (!quit) {
            if (!scanner.hasNextLine()) {
                quit = true; // if no more input, stop loop
                break;
            }

            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue; // ignore blank Enters
            }

            if (line.equalsIgnoreCase("quit")) {
                quit = true;
                System.out.println("Quitting real-time mode.");
            }  else if (line.equalsIgnoreCase("status")) {
                sim.printStatus();
            } else if (line.equalsIgnoreCase("help")) {
                printHelp();
            } else {
                handleRequestLine(line);
            }
        }
    }

    private void printHelp() {
        System.out.println();
        System.out.println("Commands: ");
        System.out.println(" <from> <to>:   add a request (Example: 5 32)");
        System.out.println(" status:        print all elevators");
        System.out.println(" help:          shows this list");
        System.out.println(" quit:          stop real-time mode");
    }

    private void handleRequestLine (String line) {
        String[] parts = line.split("\\s+"); // split by any spaces / tabs
        if (parts.length !=2) {
            System.out.println("Invalid command, please type 'help'.");
            return;
        }

        try {
            int fromFloor = Integer.parseInt(parts[0]);
            int toFloor = Integer.parseInt(parts[1]);

            if (!Request.isValid(fromFloor, toFloor)) {
                System.out.println("Invalid request: floors must be 1-50 and from != to.");
                return;
            }

            Request request = new Request(0, fromFloor, toFloor); // time is 0 for typed requests
            sim.addRequest(request);
            SimLogger.log("Request " + request + "added");
        } catch (NumberFormatException e) {
            // not numbers so invalid request command
            System.out.println("Invalid command, please type 'help'.");
        }
    }

}
