import ui.LoginFrame;
import util.Theme;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        Theme.init();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
