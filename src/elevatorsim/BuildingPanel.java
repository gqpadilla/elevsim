package elevatorsim;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import javax.swing.JPanel;

// Draws the building: one row per floor, one shaft per elevator, and each elevator as a gray box.
// ref: https://www.geeksforgeeks.org/java/java-swing-jpanel-with-examples/
// idea: Swing calls paintComponent whenever the panel has to be drawn, so the picture is built there
public class BuildingPanel extends JPanel {

    private static final int FLOOR_HEIGHT = 14;    // px per floor, 50 floors fit in about 700 px
    private static final int SHAFT_WIDTH = 105;    // arbitrary, wide enough for the text inside a box
    private static final int LEFT = 30;            // room on the left for the floor numbers
    private static final int TOP = 10;             // small gap above floor 50 and below floor 1

    private Building building;

    public BuildingPanel(Building building) {
        this.building = building;
        setBackground(Color.WHITE);
        int width = LEFT + Config.NUM_ELEVATORS * SHAFT_WIDTH + 1;     // +1 so the last shaft line isn't cut off
        int height = TOP + Config.NUM_FLOORS * FLOOR_HEIGHT + TOP;
        setPreferredSize(new Dimension(width, height));     // big enough for all floors, the scroll pane shows a part
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);    // clears the old picture with the white background
        drawFloors(g);
        drawShafts(g);
        drawElevators(g);
    }

    // Top y of a floor's row. Floor 50 is at the top, so a higher floor gets a smaller y.
    private int floorY(int floor) {
        return TOP + (Config.NUM_FLOORS - floor) * FLOOR_HEIGHT;
    }

    // A thin line under every floor, and the floor number for the lobby and every 5th floor.
    private void drawFloors(Graphics g) {
        int right = LEFT + Config.NUM_ELEVATORS * SHAFT_WIDTH;
        for (int f = Config.BOTTOM_FLOOR; f <= Config.NUM_FLOORS; f++) {
            int y = floorY(f) + FLOOR_HEIGHT;   // bottom edge of the row
            g.setColor(Color.LIGHT_GRAY);       // light, so the floor lines don't hide the elevators
            g.drawLine(LEFT, y, right, y);
            if (f == Config.BOTTOM_FLOOR || f % 5 == 0) {
                g.setColor(Color.BLACK);
                g.drawString(String.valueOf(f), 5, y - 2);  // -2: text sits just above the line
            }
        }
    }

    // One vertical line on each side of every shaft.
    private void drawShafts(Graphics g) {
        g.setColor(Color.BLACK);
        int bottom = floorY(Config.BOTTOM_FLOOR) + FLOOR_HEIGHT;
        for (int i = 0; i <= Config.NUM_ELEVATORS; i++) {   // <=: 4 shafts need 5 lines
            int x = LEFT + i * SHAFT_WIDTH;
            g.drawLine(x, TOP, x, bottom);
        }
    }

    // Each elevator is a gray box with a black outline in its own shaft, at its current floor.
    private void drawElevators(Graphics g) {
        for (Elevator e : building.getElevators()) {
            int x = LEFT + (e.getId() - 1) * SHAFT_WIDTH + 3;   // ids start at 1, shafts at 0; 3 px gap from the wall
            int y = floorY(e.getCurrentFloor()) + 2;            // 2 px gap from the floor line above
            int w = SHAFT_WIDTH - 6;                            // same 3 px gap on both sides
            int h = FLOOR_HEIGHT - 3;
            g.setColor(Color.LIGHT_GRAY);
            g.fillRect(x, y, w, h);
            g.setColor(Color.BLACK);
            g.drawRect(x, y, w, h);
            String label = label(e);
            int textX = x + (w - g.getFontMetrics().stringWidth(label)) / 2;   // centered in the box
            g.drawString(label, textX, y + h - 1);
        }
    }

    // Text inside the box: "E1 open" while the doors are open, otherwise id and load, e.g. "E1 3/10".
    private String label(Elevator e) {
        if (e.getState() == ElevatorState.OUT_OF_SERVICE) {
            return "E" + e.getId() + " OUT";
        }
        if (e.getState() == ElevatorState.DOORS_OPEN) {
            return "E" + e.getId() + " open";
        }
        return "E" + e.getId() + " " + e.getLoad() + "/" + Config.CAPACITY;
    }
}
