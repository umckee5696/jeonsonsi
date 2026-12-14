import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

// 리뷰 전문을 띄어쓰기 단위로 줄바꿈하고, 단점에 해당하는 부분에 형광펜을 칠한다
class HighlightText extends JComponent {
	private static final Color MARK = new Color(255, 226, 120);
	private final List<String> words = new ArrayList<>();
	private final List<Integer> starts = new ArrayList<>();
	private final int hs, he;
	private int lastWidth = -1;

	HighlightText(String text, String highlight, Font font, Color color) {
		int pos = 0;
		for (String w : text.split(" ")) {
			words.add(w);
			starts.add(pos);
			pos += w.length() + 1;
		}
		int at = highlight == null ? -1 : text.indexOf(highlight);
		hs = at;
		he = at < 0 ? -1 : at + highlight.length();
		setFont(font);
		setForeground(color);
		setAlignmentX(LEFT_ALIGNMENT);
	}

	private boolean marked(int k) {
		int a = starts.get(k), b = a + words.get(k).length();
		return hs >= 0 && a < he && b > hs;
	}

	private List<List<Integer>> lines(int width) {
		FontMetrics fm = getFontMetrics(getFont());
		int space = fm.stringWidth(" ");
		List<List<Integer>> out = new ArrayList<>();
		List<Integer> line = new ArrayList<>();
		int x = 0;
		for (int k = 0; k < words.size(); k++) {
			int w = fm.stringWidth(words.get(k));
			if (!line.isEmpty() && x + space + w > width) {
				out.add(line);
				line = new ArrayList<>();
				x = 0;
			}
			x += (line.isEmpty() ? 0 : space) + w;
			line.add(k);
		}
		out.add(line);
		return out;
	}

	@Override
	public Dimension getPreferredSize() {
		int w = getWidth() > 0 ? getWidth() : 240;
		FontMetrics fm = getFontMetrics(getFont());
		return new Dimension(w, lines(w).size() * (fm.getHeight() + 4) + 2);
	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	@Override
	public void setBounds(int x, int y, int w, int h) {
		super.setBounds(x, y, w, h);
		if (w != lastWidth) {
			lastWidth = w;
			SwingUtilities.invokeLater(this::revalidate);
		}
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setFont(getFont());
		FontMetrics fm = g2.getFontMetrics();
		int space = fm.stringWidth(" ");
		int lh = fm.getHeight() + 4;
		int y = 2;
		for (List<Integer> line : lines(getWidth())) {
			// 먼저 형광펜, 그다음 글자 (붙어 있는 표시 단어는 사이 띄어쓰기까지 칠한다)
			int x = 0;
			for (int i = 0; i < line.size(); i++) {
				int k = line.get(i);
				int w = fm.stringWidth(words.get(k));
				if (marked(k)) {
					boolean nextMarked = i + 1 < line.size() && marked(line.get(i + 1));
					g2.setColor(MARK);
					g2.fillRoundRect(x - 2, y, w + 4 + (nextMarked ? space : 0), fm.getHeight() + 1, 6, 6);
				}
				x += w + space;
			}
			x = 0;
			g2.setColor(getForeground());
			for (int k : line) {
				g2.drawString(words.get(k), x, y + fm.getAscent());
				x += fm.stringWidth(words.get(k)) + space;
			}
			y += lh;
		}
		g2.dispose();
	}
}
