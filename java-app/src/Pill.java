import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 알약 모양 배지
class Pill extends JLabel {
	private final Color bg;

	Pill(String text, Color fg, Color bg, Font font) {
		super(text);
		this.bg = bg;
		setForeground(fg);
		setFont(font);
		setBorder(new EmptyBorder(4, 8, 4, 8));
		setAlignmentX(LEFT_ALIGNMENT);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(bg);
		g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);   // 배달 앱 배지처럼 살짝 둥근 네모
		g2.dispose();
		super.paintComponent(g);
	}

	@Override
	public Dimension getMaximumSize() {
		return getPreferredSize();
	}
}
