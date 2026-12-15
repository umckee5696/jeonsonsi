import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

// 띄어쓰기 단위로만 줄을 바꾸는 글 (한국어 단어가 중간에 끊기지 않게)
class WrapText extends JComponent {
	private final String text;
	private int lastWidth = -1;

	WrapText(String text, Font font, Color color) {
		this.text = text;
		setFont(font);
		setForeground(color);
		setAlignmentX(LEFT_ALIGNMENT);
	}

	// 한국어 줄바꿈 기준
	// 1) 뜻 덩어리는 끊지 않는다: 보조 용언(보세요·있어요 등)과 의존 명사(수·것 등)는 앞말에 붙여 한 덩어리로 넘긴다.
	//    문장 안에서 직접 묶고 싶으면 글자 사이를 줄바꿈 없는 공백(\u00A0)으로 쓴다
	// 2) 마지막 줄에 한 덩어리만 남기지 않는다
	// 3) 줄 길이를 고르게: 줄 수가 늘지 않는 한 폭을 좁혀 가며 가장 고른 나눔을 고른다
	private static final java.util.Set<String> GLUE_NEXT = new java.util.HashSet<>(java.util.Arrays.asList(
			"보세요", "보세요.", "봐요", "봐요.", "주세요", "주세요.", "있어요", "있어요.", "있었어요", "있었어요.",
			"없어요", "없어요.", "했어요", "했어요.", "같아요", "같아요.", "수", "것", "거", "때", "중", "곳은", "곳이에요."));

	private List<String> chunks(String para) {
		List<String> out = new ArrayList<>();
		for (String w : para.split(" ")) {
			if (w.isEmpty()) continue;
			if (!out.isEmpty() && GLUE_NEXT.contains(w))
				out.set(out.size() - 1, out.get(out.size() - 1) + "\u00A0" + w);
			else
				out.add(w);
		}
		return out;
	}

	private List<List<String>> greedy(List<String> cs, int width, FontMetrics fm) {
		List<List<String>> lines = new ArrayList<>();
		List<String> cur = new ArrayList<>();
		for (String c : cs) {
			cur.add(c);
			if (cur.size() > 1 && fm.stringWidth(join(cur)) > width) {
				cur.remove(cur.size() - 1);
				lines.add(cur);
				cur = new ArrayList<>();
				cur.add(c);
			}
		}
		if (!cur.isEmpty()) lines.add(cur);
		// 2) 마지막 줄 외톨이 방지
		int n = lines.size();
		if (n >= 2 && lines.get(n - 1).size() == 1 && lines.get(n - 2).size() >= 3) {
			List<String> prev = lines.get(n - 2);
			lines.get(n - 1).add(0, prev.remove(prev.size() - 1));
		}
		return lines;
	}

	private static String join(List<String> cs) {
		return String.join(" ", cs).replace('\u00A0', ' ');
	}

	private List<String> lines(int width) {
		FontMetrics fm = getFontMetrics(getFont());
		List<String> out = new ArrayList<>();
		for (String para : text.split("\n")) {
			List<String> cs = chunks(para);
			List<List<String>> best = greedy(cs, width, fm);
			// 3) 줄 수가 그대로인 한 폭을 줄여 보며 줄 길이가 가장 고른 나눔을 찾는다
			if (best.size() >= 2) {
				int lo = width / 2;
				for (int w = width - 8; w >= lo; w -= 8) {
					List<List<String>> t = greedy(cs, w, fm);
					if (t.size() != best.size()) break;
					boolean fits = true;
					for (List<String> l : t) if (fm.stringWidth(join(l)) > width) fits = false;
					if (fits) best = t;
				}
			}
			for (List<String> l : best) out.add(join(l));
		}
		return out;
	}

	@Override
	public Dimension getPreferredSize() {
		int w = getWidth() > 0 ? getWidth() : 240;
		FontMetrics fm = getFontMetrics(getFont());
		return new Dimension(w, lines(w).size() * (fm.getHeight() + 2) + 2);
	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	// 폭이 바뀌면 줄 수가 달라지므로 다시 배치한다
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
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setFont(getFont());
		g2.setColor(getForeground());
		FontMetrics fm = g2.getFontMetrics();
		int y = 1 + fm.getAscent();
		for (String line : lines(getWidth())) {
			g2.drawString(line, 0, y);
			y += fm.getHeight() + 2;
		}
		g2.dispose();
	}
}
