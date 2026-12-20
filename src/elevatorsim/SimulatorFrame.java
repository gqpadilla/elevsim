package elevatorsim;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.Timer;

// The GUI window: the building in the middle.
// ref: https://www.geeksforgeeks.org/java/java-jframe/
// idea: the JFrame is the window, BorderLayout puts each part in its own area (top, center, bottom)
public class SimulatorFrame extends JFrame {

    private static final int VISIBLE_HEIGHT = 440;  // arbitrary, shows about 30 floors, scroll for the rest

    private Simulation sim;
    private BuildingPanel buildingPanel;

    public SimulatorFrame(Simulation sim) {
        super("Elevator Simulation");
        this.sim = sim;

        buildingPanel = new BuildingPanel(sim.getBuilding());
        JScrollPane buildingScroll = new JScrollPane(buildingPanel);
        Dimension full = buildingPanel.getPreferredSize();
        buildingScroll.setPreferredSize(new Dimension(full.width + 30, VISIBLE_HEIGHT));    // +30: room for the scroll bar
        add(buildingScroll, BorderLayout.CENTER);

        startRepaintTimer();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);    // closing the window ends the program
        pack();
        setLocationRelativeTo(null);    // center on the screen
        // start scrolled to the bottom, where the lobby is and every elevator starts
        buildingPanel.scrollRectToVisible(new Rectangle(0, full.height - 1, 1, 1));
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
