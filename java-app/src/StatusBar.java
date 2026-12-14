import java.awt.*;
import javax.swing.*;

// 갤럭시 상태 표시줄: 왼쪽 시각, 오른쪽 와이파이·신호·배터리를 직접 그린다
class StatusBar extends JComponent {
	private final Font font;
	private Color bg = Color.WHITE;   // 화면마다 머리 색과 이어지게 바꾼다
	private boolean dark;             // 어두운 바탕(지도)이면 글자를 밝게
	private String note;              // 가운데 작은 표시 (시연 모드일 때)

	void setDark(boolean d) {
		dark = d;
		repaint();
	}

	void setNote(String n) {
		note = n;
		repaint();
	}

	void setBackgroundColor(Color c) {
		bg = c;
		repaint();
	}

	StatusBar(Font font) {
		this.font = font;
		setPreferredSize(new Dimension(360, 28));
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setColor(bg);
		g2.fillRect(0, 0, getWidth(), getHeight());
		Color ink = dark ? new Color(236, 232, 248) : new Color(25, 28, 32);
		g2.setColor(ink);
		g2.setFont(font);
		g2.drawString("12:45", 18, 19);
		// 가운데 펀치홀 카메라
		g2.fillOval(getWidth() / 2 - 5, 9, 10, 10);
		int x = getWidth() - 96;
		// 와이파이: 부채꼴 세 개
		g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int r = 4; r <= 12; r += 4)
			g2.drawArc(x + 8 - r, 19 - r, r * 2, r * 2, 45, 90);
		g2.fillOval(x + 7, 17, 3, 3);
		// 신호: 오른쪽이 높은 삼각형
		Polygon tri = new Polygon(new int[] { x + 24, x + 36, x + 36 }, new int[] { 20, 20, 8 }, 3);
		g2.fillPolygon(tri);
		// 배터리: 가로 막대 + 퍼센트
		g2.drawRoundRect(x + 42, 9, 20, 11, 4, 4);
		g2.fillRoundRect(x + 44, 11, 13, 7, 2, 2);
		g2.fillRect(x + 63, 12, 2, 5);
		g2.setFont(font.deriveFont(11f));
		g2.drawString("78%", x + 68, 19);
		if (note != null) {
			// 시연 모드: 펀치홀 오른쪽에 주황 알약으로 표시한다
			g2.setFont(font.deriveFont(10f));
			int w = g2.getFontMetrics().stringWidth(note) + 12;
			int nx = getWidth() / 2 + 12;
			g2.setColor(Style.BRAND);
			g2.fillRoundRect(nx, 6, w, 16, 16, 16);
			g2.setColor(Color.WHITE);
			g2.drawString(note, nx + 6, 18);
		}
		g2.dispose();
	}
}
