import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

// 리뷰 전문을 띄어쓰기 단위로 줄바꿈하고, 단점에 해당하는 부분에 형광펜을 칠한다.
// 줄 수를 정하면 형광펜이 있는 줄을 중심으로 그만큼만 보여 주고, 잘린 앞뒤에는 …를 붙인다
class HighlightText extends JComponent {
	private static final Color MARK = new Color(255, 226, 120);
	private final List<String> words = new ArrayList<>();
	private final List<Integer> starts = new ArrayList<>();
	private final int hs, he;
	private int lastWidth = -1;
	private int maxLines;            // 0이면 전부, 아니면 이 줄 수까지만
	private Runnable onCutChange;    // 잘림 여부가 바뀌면 알려 줄 곳 (더 보기 표시용)
	private boolean cut;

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

	void setMaxLines(int n) {
		maxLines = n;
		revalidate();
		repaint();
	}

	int getMaxLines() { return maxLines; }

	void setOnCutChange(Runnable r) { onCutChange = r; }

	// 지금 폭에서 줄이 잘리는가 (전부 보이게 해 두었으면 그때도 잘릴 만큼 긴지)
	boolean isLong() {
		int w = getWidth() > 0 ? getWidth() : 240;
		return maxLines > 0 ? cut : lines(w).size() > 3;
	}

	// 보여 줄 줄: 형광펜이 시작하는 줄의 한 줄 앞부터 maxLines줄 (앞뒤가 잘리면 …를 붙일 자리만큼 좁혀서 나눈다)
	private List<List<Integer>> shown(int width) {
		List<List<Integer>> all = lines(width);
		if (maxLines <= 0 || all.size() <= maxLines) {
			setCut(false);
			return all;
		}
		all = lines(width - getFontMetrics(getFont()).stringWidth("… "));
		int first = 0;
		for (int i = 0; i < all.size() && first == 0; i++)
			for (int k : all.get(i)) if (marked(k)) { first = i; break; }
		int start = Math.max(0, Math.min(first - 1, all.size() - maxLines));
		setCut(true);
		cutBefore = start > 0;
		cutAfter = start + maxLines < all.size();
		return all.subList(start, start + maxLines);
	}

	private boolean cutBefore, cutAfter;

	private void setCut(boolean c) {
		if (!c) { cutBefore = false; cutAfter = false; }
		if (c != cut) {
			cut = c;
			if (onCutChange != null) SwingUtilities.invokeLater(onCutChange);
		}
	}

	@Override
	public Dimension getPreferredSize() {
		int w = getWidth() > 0 ? getWidth() : 240;
		FontMetrics fm = getFontMetrics(getFont());
		return new Dimension(w, shown(w).size() * (fm.getHeight() + 4) + 2);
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
			SwingUtilities.invokeLater(() -> revalidate());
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
		List<List<Integer>> rows = shown(getWidth());
		int dots = fm.stringWidth("… ");
		for (int r = 0; r < rows.size(); r++) {
			List<Integer> line = rows.get(r);
			int x0 = r == 0 && cutBefore ? dots : 0;
			if (x0 > 0) {
				g2.setColor(Style.SUB);
				g2.drawString("…", 0, y + fm.getAscent());
			}
			// 먼저 형광펜, 그다음 글자 (붙어 있는 표시 단어는 사이 띄어쓰기까지 칠한다)
			int x = x0;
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
			x = x0;
			g2.setColor(getForeground());
			for (int k : line) {
				g2.drawString(words.get(k), x, y + fm.getAscent());
				x += fm.stringWidth(words.get(k)) + space;
			}
			if (r == rows.size() - 1 && cutAfter) {
				g2.setColor(Style.SUB);
				g2.drawString("…", x, y + fm.getAscent());
			}
			y += lh;
		}
		g2.dispose();
	}
}
