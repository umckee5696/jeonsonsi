import java.awt.*;
import javax.swing.*;

// 둥근 모서리 + 옅은 그림자 카드. 펼침에 따라 높이가 바뀌므로 최대 높이를 매번 계산한다
class RoundPanel extends JPanel {
	private final Color fill;
	private final int radius;
	private final boolean shadow;
	private Hover hover;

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

	void pressableBy(JComponent trigger) {
		trigger.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		hover = Hover.track(trigger, this);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth(), h = getHeight() - (shadow ? 3 : 0);
		// 그림자는 그리지 않는다 (요즘 앱처럼 회색 바탕 위 흰 카드만으로 구분)
		g2.setColor(hover == null ? fill : hover.tint(fill));
		g2.fillRoundRect(0, 0, w, h, radius, radius);
		g2.dispose();
	}
}
