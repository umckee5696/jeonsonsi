import java.awt.*;
import javax.swing.*;

// 화면 아래에 잠깐 떴다 사라지는 안내 글 (창의 유리판에 그린다).
// 마우스 리스너를 달지 않아서 떠 있는 동안에도 아래 화면을 그대로 누를 수 있다
class Toast extends JComponent {
	private String text;
	private final Timer hide = new Timer(2600, e -> close());

	Toast() {
		hide.setRepeats(false);
	}

	void show(String t) {
		text = t;
		setVisible(true);
		repaint();
		hide.restart();
	}

	private void close() {
		hide.stop();
		setVisible(false);
	}

	@Override
	protected void paintComponent(Graphics g) {
		if (text == null) return;
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setFont(Style.font(13, true));
		FontMetrics fm = g2.getFontMetrics();
		String[] lines = text.split("\n");
		int w = 0;
		for (String l : lines) w = Math.max(w, fm.stringWidth(l));
		w = Math.min(w + 32, getWidth() - 32);
		int lh = fm.getHeight() + 2, h = lines.length * lh + 20;
		int x = (getWidth() - w) / 2, y = getHeight() - 130 - h;   // 아래 버튼·카드를 가리지 않게
		g2.setColor(new Color(25, 31, 40, 235));
		g2.fillRoundRect(x, y, w, h, 18, 18);
		g2.setColor(Color.WHITE);
		for (int i = 0; i < lines.length; i++) {
			int tw = fm.stringWidth(lines[i]);
			g2.drawString(lines[i], x + (w - tw) / 2, y + 10 + fm.getAscent() + i * lh);
		}
		g2.dispose();
	}
}
