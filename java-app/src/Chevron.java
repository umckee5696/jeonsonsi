import java.awt.*;
import javax.swing.*;

// 누르면 어떻게 되는지 알려 주는 화살표: › 다음 화면, ⌄ 펼치기, ⌃ 접기
class Chevron extends JComponent {
	enum Dir { RIGHT, DOWN, UP }
	private Dir dir;
	private final Hover rotation;
	private final Color color;

	Chevron(Dir dir, Color color) {
		this.dir = dir;
		rotation = new Hover(this, dir == Dir.UP ? 1 : 0);
		this.color = color;
		setPreferredSize(new Dimension(16, 16));
		setMinimumSize(new Dimension(16, 16));
		setMaximumSize(new Dimension(16, 16));
	}

	void setDir(Dir d) {
		dir = d;
		rotation.to(d == Dir.UP ? 1 : 0);
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(color);
		g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		int cx = getWidth() / 2, cy = getHeight() / 2;
		if (dir == Dir.RIGHT) g2.drawPolyline(new int[] {cx - 2, cx + 3, cx - 2}, new int[] {cy - 5, cy, cy + 5}, 3);
		else {
			g2.rotate(Math.PI * rotation.value(), cx, cy);
			g2.drawPolyline(new int[] {cx - 5, cx, cx + 5}, new int[] {cy - 2, cy + 3, cy - 2}, 3);
		}
		g2.dispose();
	}
}
