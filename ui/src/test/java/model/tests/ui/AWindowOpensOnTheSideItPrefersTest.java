package model.tests.ui;

import com.fpetrola.oozx.speccy.windows.AttachedFrame;
import com.fpetrola.oozx.speccy.windows.AttachedFrame.Dock;
import org.junit.jupiter.api.Test;

import javax.swing.JDesktopPane;
import javax.swing.JInternalFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AWindowOpensOnTheSideItPrefersTest {

  private static final class Clipped extends AttachedFrame {
    Clipped(Dock side) {
      super("Clipped");
      if (side != null) prefersDock(side);
      assemble(new JPanel());
      setSize(200, 150);
    }

    protected String expandTip() {
      return "";
    }

    protected String attachTip() {
      return "";
    }
  }

  @Test
  void theOneItAskedForOrBelow() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JInternalFrame machine = machine();
      Clipped map = on(machine, Dock.RIGHT), deck = on(machine, null);

      map.attachTo(machine);
      deck.attachTo(machine);

      assertEquals(Dock.RIGHT, map.dockedTo());
      assertTrue(map.getX() >= machine.getX() + machine.getWidth() - 20, "beside it, at " + map.getBounds());
      assertEquals(Dock.BOTTOM, deck.dockedTo());
    });
  }

  @Test
  void aMachineItAskedForGoesAboveItWhateverItPrefers() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JInternalFrame machine = machine();
      Clipped map = on(machine, Dock.RIGHT);
      map.setLocation(50, 400);

      map.takeMachine(machine);

      assertEquals(Dock.BOTTOM, map.dockedTo());
      assertTrue(machine.getY() < map.getY(), "the machine is above");
    });
  }

  private static JInternalFrame machine() {
    JInternalFrame machine = new JInternalFrame("Machine");
    machine.setBounds(100, 50, 400, 300);
    new JDesktopPane().add(machine);
    return machine;
  }

  private static Clipped on(JInternalFrame machine, Dock side) {
    Clipped window = new Clipped(side);
    machine.getParent().add(window);
    return window;
  }
}
