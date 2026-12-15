package elevatorsim;

// ref: https://www.geeksforgeeks.org/java/synchronization-in-java/
// idea: two threads changing the same counter simultaneously may lose updates, but synchronized will make each increment happen one after the other
public class RaceDemo {
    private static int unsafe = 0; // shared by both threads with no protection
    private static int safe = 0; // also shared, only changed inside a synchronized method

    private static void addUnsafe() {
        unsafe++; // not safe: read + add + write can interleave between threads
    }

    private static synchronized void addSafe() {
        safe++; // synchronized: only one thread can run this at a time
    }

    public static void main(String[] args) throws InterruptedException{
        Thread t1 = new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < 100000; i++) { // arbitrary, number big enough for 2 threads to overlap a lot but still run fast
                    addUnsafe();
                    addSafe();
                }
            }
        });

        Thread t2 = new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < 100000; i++) { // arbitraty, same as t1 (expected total is t1 + t2 = 200000)
                    addUnsafe();
                    addSafe();
                }
            }
        });

        t1.start();
        t2.start();
        t1.join(); // wait for t1 to finish before printing
        t2.join(); // wait for t2 to finish before printing

        System.out.println("Unsafe total " + unsafe + " (expected 200000)");
        System.out.println("Safe total " + safe + " (expected 200000)");
    }
}
