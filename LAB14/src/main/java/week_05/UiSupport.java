package week_05;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.UIManager;

/**
 * Tiện ích dùng chung cho các JFrame: màu đạt chuẩn WCAG AA trên nền Nimbus,
 * phím Escape đóng cửa sổ phụ và liên kết trợ năng cho nhãn và nút bấm.
 */
final class UiSupport {

    static final Color STATUS_SUCCESS = new Color(0, 100, 0);
    static final Color STATUS_ERROR = new Color(185, 28, 28);

    private UiSupport() {
    }

    static void applyNimbusLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
        }
    }

    static void configureForm(JFrame frame, boolean closeOnEscape, JButton defaultButton, AbstractButton... buttons) {
        frame.setLocationRelativeTo(null);
        if (defaultButton != null) {
            frame.getRootPane().setDefaultButton(defaultButton);
        }
        if (closeOnEscape) {
            frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeForm");
            frame.getRootPane().getActionMap().put("closeForm", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    frame.dispose();
                }
            });
        }
        Cursor hand = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
        for (AbstractButton button : buttons) {
            if (button != null) {
                button.setCursor(hand);
            }
        }
    }

    static void bindLabel(JLabel label, Component target, String accessibleName) {
        if (label != null && target != null) {
            label.setLabelFor(target);
        }
        if (target != null && accessibleName != null && !accessibleName.isBlank()) {
            target.getAccessibleContext().setAccessibleName(accessibleName);
        }
    }
}
