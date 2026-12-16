package elevatorsim;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

// Prints simulation messages with the time since start and the name of the thread that printed them.
public class SimLogger {

    private static long startTime = System.currentTimeMillis();   // until start() is called, time counts from class load
    private static PrintWriter fileWriter = null; // null for no log file open while console is working

    // ref: https://www.geeksforgeeks.org/java/synchronization-in-java/
    // idea: same lock for console and file so line from one thread is fully written before next thread
    // Call once when the simulation starts, so times begin at 0.0 s and log file is ready
    public static synchronized void start() {
        startTime = System.currentTimeMillis();

        try {
            File folder = new File("logs");
            if (!folder.exists()) {
                folder.mkdir(); // create 'logs/' folder if missing so file can be created
            }

            fileWriter = new PrintWriter(new FileWriter("logs/sim-log.txt"));
        } catch (IOException e) {
            fileWriter = null; // keep running without the file

            System.out.println("WARNING: Could not open logs/sim-log.txt, console logging only.");
        }
    }

    // ref: https://www.geeksforgeeks.org/java/synchronization-in-java/
    // idea: static synchronized so only one thread prints a line at a time
    public static synchronized void log(String msg) {
        double seconds = (System.currentTimeMillis() - startTime) / 1000.0;   // ms -> s
        // %6.1f: 6 characters wide, 1 decimal, so the columns line up ("[  12.4s]")
        String line = String.format("[%6.1fs] [%s] %s", seconds, Thread.currentThread().getName(), msg);
        System.out.println(line);
        if (fileWriter != null) {
            fileWriter.println(line);
            fileWriter.flush(); // write immedistely so the file has the line even if sudden program stop
        }
    }

    // Close
    public static synchronized void close() {
        if (fileWriter != null) {
            fileWriter.close();
            fileWriter = null; // mark as closed so it doesnt write on a closed file
        }
    }

    // private so nobody can do "new SimLogger()", this class only has static methods
    private SimLogger() {
    }
}
