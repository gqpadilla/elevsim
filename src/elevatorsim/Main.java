package elevatorsim;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;
import javax.swing.SwingUtilities;

// Entry point of the program: prints the banner and config, runs the small tests, then the simulation.
public class Main {

    private static  final String DEFAULT_CSV = "data/sample_basic.csv";

    public static void main(String[] args) throws InterruptedException {
        printBanner();
        printConfig();

        Scanner scanner = new Scanner(System.in);

        // Menu for diff modes
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            if (choice.equals("1")) {
                runCsvMode(scanner);
            } else if (choice.equals("2")) {
                runRealTimeMode(scanner);
            } else if (choice.equals("3")) {
                runGuiMode();
                running = false;   // the window takes over, closing it ends the program
            } else if (choice.equals("4")) {
                running = false;   // Exit
            } else {
                System.out.println ("Invalid input.");
            }
        }

        scanner.close();
    }

    // Choice 1: load CSV, run through a Simulation, and wait til finish
    private static void runCsvMode(Scanner scanner) throws InterruptedException {
        System.out.println("CSV path (Enter = " + DEFAULT_CSV + "): ");

        String path = scanner.nextLine().trim();
        if (path.isEmpty()) {
            path = DEFAULT_CSV; // Entering will keep the sample file
        }

        ArrayList <Request> requests;
        try {
            requests = CsvLoader.load(path);
        } catch (IOException e) {
            System.out.println ("Could not read " + path + ": " + e.getMessage());
            return; // back to menu instead of crashing
        }

        System.out.println ("Loaded " + requests.size() + " requests.");

        Simulation sim = new Simulation();
        sim.start();

        // CSV Mode gets auto status table every 5 secs
        StatusPrinter statusPrinter = new StatusPrinter(sim);
        Thread statusThread = new Thread(statusPrinter, "StatusPrinter");  // thread name appears in log

        // ref:  https://www.geeksforgeeks.org/java/java-threads/
        // idea: daemon thread, can exit without waiting for it
        statusThread.setDaemon(true); // daemon: leftover status thread musnt keep the program alive
        statusThread.start();

        CsvFeeder feeder = new CsvFeeder(requests, sim.getQueue());
        Thread feederThread = new Thread(feeder, "CsvFeeder"); // thread name appears in log
        feederThread.start();

        while (!sim.isDone(feeder.finished)) {
            Thread.sleep(500); // arbitrary, 500 ms poll interval so main doesnt busy wait/spin
        }

        feederThread.join(); // feeder must be done before queue closes
        statusPrinter.stopRunning();
        statusThread.interrupt(); // wake from 5 sec sleep to end immediately
        sim.stop();
        System.out.println("Simulation finished.");
    }

    // Choice 2: start elevators, let user type request while moving
    private static void runRealTimeMode(Scanner scanner) throws InterruptedException{
        Simulation sim = new Simulation();
        sim.start();

        // Pass Scanner from Main so only one Scanner reads System.in
        ConsoleInput input = new ConsoleInput(sim, scanner);
        Thread inputThread = new Thread(input, "ConsoleInput"); // thread name appears in log
        inputThread.start();

        inputThread.join(); // wait until user types "quit"
        sim.stop();
        System.out.println("Real-time Mode finished.");
    }

    // Choice 3: start the simulation and open the window. Closing the window ends the program.
    private static void runGuiMode() {
        final Simulation sim = new Simulation();    // final: used inside the Runnable below
        sim.start();
        // Swing windows must be created on the Swing event thread (EDT), not on main
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new SimulatorFrame(sim).setVisible(true);
            }
        });
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("Chooose the input mode number: ");
        System.out.println("1) Run from CSV file");
        System.out.println("2) Real-time input");
        System.out.println("3) GUI mode");
        System.out.println("4) Exit");
        System.out.println(">>> ");
    }

    private static void printBanner() {
        System.out.println("=================================");    // just a divider line for the banner
        System.out.println(" Elevator Simulation (Java Threads)");
        System.out.println(" " + Config.NUM_ELEVATORS + " elevators, " + Config.NUM_FLOORS + " floors");
        System.out.println("=================================");
    }

    // Prints every value from Config so the settings can be checked at a glance.
    private static void printConfig() {
        System.out.println("Config:");
        System.out.println("  elevators:     " + Config.NUM_ELEVATORS);
        System.out.println("  floors:        " + Config.BOTTOM_FLOOR + " to " + Config.NUM_FLOORS);
        System.out.println("  floor travel:  " + Config.FLOOR_TRAVEL_MS + " ms");
        System.out.println("  doors open:    " + Config.DOOR_OPEN_MS + " ms");
        System.out.println("  capacity:      " + Config.CAPACITY + " people");
        System.out.println();   // blank line before the next message
    }
}
