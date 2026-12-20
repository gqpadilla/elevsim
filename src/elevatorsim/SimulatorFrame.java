package elevatorsim;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;

// The GUI window: controls on top, the building in the middle, the log at the bottom.
// ref: https://www.geeksforgeeks.org/java/java-jframe/
// idea: the JFrame is the window, BorderLayout puts each part in its own area (top, center, bottom)
public class SimulatorFrame extends JFrame {

    private static final int VISIBLE_HEIGHT = 440;  // arbitrary, shows about 30 floors, scroll for the rest

    private Simulation sim;
    private BuildingPanel buildingPanel;
    private JTextField fromField = new JTextField(3);   // 3 columns: enough for "50"
    private JTextField toField = new JTextField(3);
    private JButton callButton = new JButton("Call Elevator");
    private JButton loadButton = new JButton("Load CSV...");
    private JButton stopButton = new JButton("Stop");
    private JButton pauseButton = new JButton("Pause");
    private JCheckBox randomBox = new JCheckBox("Random traffic");
    private RandomTraffic randomTraffic = null;     // null while the random traffic thread isn't running

    public SimulatorFrame(Simulation sim) {
        super("Elevator Simulation");
        this.sim = sim;

        add(createControls(), BorderLayout.NORTH);

        buildingPanel = new BuildingPanel(sim.getBuilding());
        JScrollPane buildingScroll = new JScrollPane(buildingPanel);
        Dimension full = buildingPanel.getPreferredSize();
        buildingScroll.setPreferredSize(new Dimension(full.width + 30, VISIBLE_HEIGHT));    // +30: room for the scroll bar
        add(buildingScroll, BorderLayout.CENTER);

        // ref: https://www.geeksforgeeks.org/java/java-swing-jtextarea/
        // idea: a read-only text area in a scroll pane shows the same lines as the console
        JTextArea logArea = new JTextArea(10, 0);  // 10 rows; width follows the window
        logArea.setEditable(false);
        logArea.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 12));  // columns line up like the console
        add(new JScrollPane(logArea), BorderLayout.SOUTH);
        SimLogger.setLogArea(logArea);

        startRepaintTimer();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);    // closing the window ends the program
        pack();
        setLocationRelativeTo(null);    // center on the screen
        // start scrolled to the bottom, where the lobby is and every elevator starts
        buildingPanel.scrollRectToVisible(new Rectangle(0, full.height - 1, 1, 1));
    }

    // Two rows on top: From/To fields and buttons, then the check boxes.
    private JPanel createControls() {
        JPanel top = new JPanel(new GridLayout(2, 1));  // 2 rows, 1 column
        top.add(createButtonRow());
        top.add(createCheckBoxRow());
        return top;
    }

    // First row: From/To fields and the buttons, left to right.
    private JPanel createButtonRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row.add(new JLabel("From"));
        row.add(fromField);
        row.add(new JLabel("To"));
        row.add(toField);
        row.add(callButton);
        row.add(loadButton);
        row.add(pauseButton);
        row.add(stopButton);

        callButton.addActionListener(e -> callElevator());
        loadButton.addActionListener(e -> loadCsv());
        stopButton.addActionListener(e -> stopSimulation());
        pauseButton.addActionListener(e -> togglePause());
        return row;
    }

    // Second row: one "in service" box per elevator, and the random traffic switch.
    private JPanel createCheckBoxRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (final Elevator elevator : sim.getBuilding().getElevators()) {
            final JCheckBox box = new JCheckBox("E" + elevator.getId() + " in service", true);  // all start in service
            // setOutOfService only moves a few requests to the queue and never waits, so it's fine on the EDT
            box.addActionListener(e -> {
                elevator.setOutOfService(!box.isSelected());
                SimLogger.log("Elevator " + elevator.getId() + (box.isSelected() ? " back in service" : " out of service"));
            });
            row.add(box);
        }
        randomBox.addActionListener(e -> toggleRandomTraffic());
        row.add(randomBox);
        return row;
    }

    // Starts the random traffic thread when ticked, stops it when unticked.
    private void toggleRandomTraffic() {
        if (randomBox.isSelected()) {
            randomTraffic = new RandomTraffic(sim.getQueue());
            new Thread(randomTraffic, "RandomTraffic").start();
        } else if (randomTraffic != null) {
            randomTraffic.stopRunning();
            randomTraffic = null;
        }
    }

    // Reads From/To, checks them, and adds the request to the queue.
    private void callElevator() {
        int from;
        int to;
        try {
            from = Integer.parseInt(fromField.getText().trim());
            to = Integer.parseInt(toField.getText().trim());
        } catch (NumberFormatException e) {
            showError("From and To must be whole numbers.");
            return;     // nothing to add
        }
        if (!Request.isValid(from, to)) {
            showError("Floors must be " + Config.BOTTOM_FLOOR + " to " + Config.NUM_FLOORS + " and different.");
            return;
        }
        Request r = new Request(0, from, to);
        SimLogger.log("added " + r);
        sim.addRequest(r);  // queue.add is quick and never waits, so it's safe to call from the EDT
    }

    // ref: https://www.geeksforgeeks.org/java/java-swing-jfilechooser/
    // idea: JFileChooser lets the user pick the CSV; the feeder thread does the timed feeding, the button only starts it
    private void loadCsv() {
        JFileChooser chooser = new JFileChooser("data");    // start in the folder with the sample files
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;     // cancelled
        }
        String path = chooser.getSelectedFile().getPath();
        ArrayList<Request> requests;
        try {
            requests = CsvLoader.load(path);
        } catch (IOException e) {
            showError("Could not read " + path + ": " + e.getMessage());
            return;
        }
        SimLogger.log("loaded " + requests.size() + " requests from " + chooser.getSelectedFile().getName());
        Thread feeder = new Thread(new CsvFeeder(requests, sim.getQueue()), "CsvFeeder");  // name shows in the log
        feeder.start();
    }

    // Freezes the elevators and random traffic, or lets them go again. Requests can still be added while paused.
    private void togglePause() {
        boolean pause = !PauseGate.isPaused();
        PauseGate.setPaused(pause);
        pauseButton.setText(pause ? "Resume" : "Pause");
        SimLogger.log(pause ? "Simulation paused" : "Simulation resumed");
    }

    // Stops the simulation. The buttons are turned off first, because nothing can be added once the queue closes.
    private void stopSimulation() {
        if (randomTraffic != null) {
            randomTraffic.stopRunning();    // no new passengers while we wait for the elevators to finish
            randomTraffic = null;
        }
        PauseGate.setPaused(false);     // a paused elevator would never finish its trip, so stop() would wait forever
        pauseButton.setText("Pause");
        pauseButton.setEnabled(false);
        randomBox.setSelected(false);
        randomBox.setEnabled(false);
        callButton.setEnabled(false);
        loadButton.setEnabled(false);
        stopButton.setEnabled(false);
        // sim.stop() joins threads and waits until every elevator is idle, which can take a while,
        // so it runs on its own thread and the window keeps redrawing meanwhile
        Thread stopper = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    sim.stop();
                } catch (InterruptedException e) {
                    // nobody interrupts the stopper, nothing to clean up
                }
                SimLogger.log("Simulation stopped");
            }
        }, "Stopper");
        stopper.start();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ref: https://www.geeksforgeeks.org/java/java-swing-jpanel-with-examples/
    // idea: swing timer repaints the panel every 100ms on the EDT, sim threads keep running separately
    // The timer runs on the Swing EDT, only reads elevator data through synchronized getters,
    // and never calls sleep or wait, so the window never freezes.
    private void startRepaintTimer() {
        Timer timer = new Timer(100, e -> buildingPanel.repaint());    // 100 ms: smooth enough, a car moves every 500 ms
        timer.start();
    }
}
