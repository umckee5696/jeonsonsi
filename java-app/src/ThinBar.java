import java.awt.*;
import javax.swing.*;

// 얇은 막대: 같은 화면 안에서는 같은 눈금(max)을 써서 길이로 비교되게 한다
class ThinBar extends JComponent {
	private final int value, max;
	private final Color fill;

	ThinBar(int value, int max, Color fill) {
		this.value = value;
		this.max = max;
		this.fill = fill;
		setPreferredSize(new Dimension(160, 20));
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth(), h = 8, y = (getHeight() - h) / 2;
		g2.setColor(new Color(238, 239, 241));
		g2.fillRoundRect(0, y, w, h, h, h);
		if (value > 0 && max > 0) {
			int len = Math.max(h, (int) Math.round((double) value * w / max));
			g2.setColor(fill);
			g2.fillRoundRect(0, y, len, h, h, h);
		}
		g2.dispose();
	}
}
