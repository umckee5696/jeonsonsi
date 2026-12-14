import java.awt.*;
import javax.swing.*;

// 탭 버튼 하나: 글자만 그린다. 흰 네모는 SegTabs가 그린다
class SegButton extends JButton {
	private boolean selected;

	SegButton(String text, Font font) {
		super(text);
		setFont(font);
		setBorderPainted(false);
		setContentAreaFilled(false);
		setFocusPainted(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	void setChosen(boolean selected) {
		this.selected = selected;
		setForeground(selected ? new Color(25, 28, 32) : new Color(120, 125, 130));
		repaint();
	}
}
