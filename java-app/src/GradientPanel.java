import java.awt.*;
import javax.swing.*;

// 그라데이션 요약 카드
class GradientPanel extends JPanel {
	private final Color from, to;

	GradientPanel(Color from, Color to) {
		this.from = from;
		this.to = to;
		setOpaque(false);
		setAlignmentX(LEFT_ALIGNMENT);
	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth(), h = getHeight() - 4;
		g2.setColor(new Color(20, 80, 60, 40));
		g2.fillRoundRect(2, 6, w - 4, h - 2, 26, 26);
		g2.setPaint(new GradientPaint(0, 0, from, w, h, to));
		g2.fillRoundRect(0, 0, w, h, 26, 26);
		// 오른쪽 위 장식 원
		g2.setColor(new Color(255, 255, 255, 22));
		g2.fillOval(w - 120, -50, 180, 180);
		g2.dispose();
	}
}
