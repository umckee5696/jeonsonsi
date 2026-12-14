import java.awt.*;
import javax.swing.*;

// 둥근 사각 아이콘 칸: 연한 배경 + 글자 하나 (음식 사진이 없을 때 쓴다)
class LetterTile extends JComponent {
	private final String mark;
	private final Color bg, fg;
	private final Font font;

	LetterTile(String mark, Color bg, Color fg, Font font, int size) {
		this.mark = mark;
		this.bg = bg;
		this.fg = fg;
		this.font = font;
		Dimension d = new Dimension(size, size);
		setPreferredSize(d);
		setMinimumSize(d);
		setMaximumSize(d);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		int s = Math.min(getWidth(), getHeight());
		g2.setColor(bg);
		g2.fillRoundRect(0, 0, s, s, 16, 16);
		g2.setFont(font);
		g2.setColor(fg);
		FontMetrics fm = g2.getFontMetrics();
		g2.drawString(mark, (s - fm.stringWidth(mark)) / 2, (s - fm.getHeight()) / 2 + fm.getAscent());
		g2.dispose();
	}
}
