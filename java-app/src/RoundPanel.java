import java.awt.*;
import javax.swing.*;

// 둥근 모서리 + 옅은 그림자 카드. 펼침에 따라 높이가 바뀌므로 최대 높이를 매번 계산한다
class RoundPanel extends JPanel {
	private final Color fill;
	private final int radius;
	private final boolean shadow;
	private int shade = 0;   // 0 보통, 2 누르는 중

	RoundPanel(Color fill, int radius, boolean shadow) {
		this.fill = fill;
		this.radius = radius;
		this.shadow = shadow;
		setOpaque(false);
		setAlignmentX(LEFT_ALIGNMENT);
	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	// trigger를 누르는 동안만 카드 색을 살짝 어둡게 한다. 손을 떼거나 벗어나면 바로 원래 색으로 돌아온다
	void pressableBy(JComponent trigger) {
		trigger.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		trigger.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mousePressed(java.awt.event.MouseEvent e) { setShade(2); }
			@Override public void mouseReleased(java.awt.event.MouseEvent e) { setShade(0); }
			@Override public void mouseExited(java.awt.event.MouseEvent e) { setShade(0); }
		});
	}

	private void setShade(int s) {
		shade = s;
		repaint();
	}

	private Color shaded() {
		float k = shade == 2 ? 0.95f : 1f;
		return new Color(Math.round(fill.getRed() * k), Math.round(fill.getGreen() * k), Math.round(fill.getBlue() * k));
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth(), h = getHeight() - (shadow ? 3 : 0);
		// 그림자는 그리지 않는다 (요즘 앱처럼 회색 바탕 위 흰 카드만으로 구분)
		g2.setColor(shaded());
		g2.fillRoundRect(0, 0, w, h, radius, radius);
		g2.dispose();
	}
}
