import ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Entry point of the CPU Scheduling Simulator. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Cross-platform look and feel so the custom colors look the same on every OS.
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new MainFrame().setVisible(true);
        });
    }
}
