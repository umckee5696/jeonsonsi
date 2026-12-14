import java.awt.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 손님 후기 화면: 한 가게에 이 앱 손님들이 남긴 응답을 자세히 보여 준다.
// 위에는 '다 좋았어요 / 불편했어요' 요약, 아래에는 불편 항목마다 비율·건수·막대, 정도별 건수, 가장 최근 글
class VoicesScreen extends JPanel {
	static final Color GOOD = new Color(52, 120, 220);   // 다 좋았어요
	static final Color BAD = Style.BRAND;                 // 불편했어요

	private final AppState state;
	private final JPanel box = new ScrollPanel();
	private final JLabel title = new JLabel(" ", SwingConstants.CENTER);
	private Restaurant current;

	VoicesScreen(AppFrame app, AppState state) {
		this.state = state;
		setLayout(new BorderLayout());
		setBackground(Color.WHITE);

		JPanel bar = new JPanel(new BorderLayout());
		bar.setBackground(Color.WHITE);
		bar.setBorder(new EmptyBorder(6, 16, 8, 16));
		JButton back = Style.circleButton("back");
		back.setToolTipText("뒤로");
		back.addActionListener(e -> app.goBack());
		bar.add(back, BorderLayout.WEST);
		title.setFont(Style.font(17, true));
		title.setForeground(Style.INK);
		bar.add(title, BorderLayout.CENTER);
		JPanel spacer = new JPanel();
		spacer.setOpaque(false);
		spacer.setPreferredSize(new Dimension(38, 38));
		bar.add(spacer, BorderLayout.EAST);
		add(bar, BorderLayout.NORTH);

		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(Color.WHITE);
		box.setBorder(new EmptyBorder(4, 20, 24, 20));
		JScrollPane sp = Style.scroll(box);
		sp.getViewport().setBackground(Color.WHITE);
		add(sp, BorderLayout.CENTER);

		state.addListener(() -> { if (current != null) render(); });
	}

	void show(Restaurant r) {
		current = r;
		title.setText("손님 후기");
		render();
		SwingUtilities.invokeLater(() -> ((JViewport) box.getParent()).setViewPosition(new Point(0, 0)));
	}

	private void render() {
		ShopVoices v = state.voicesOf(current.getId());
		box.removeAll();
		JPanel head = new JPanel(new BorderLayout());
		head.setOpaque(false);
		head.setAlignmentX(LEFT_ALIGNMENT);
		head.add(Style.text(current.getName(), 18, true, Style.INK), BorderLayout.WEST);
		head.add(Style.text("응답 " + v.getValid() + "건", 13, false, Style.SUB), BorderLayout.EAST);
		head.setMaximumSize(new Dimension(Integer.MAX_VALUE, head.getPreferredSize().height));
		box.add(head);
		box.add(Box.createVerticalStrut(12));
		if (v.getValid() == 0) {
			box.add(Style.wrap("아직 남긴 후기가 없어요.", 13, false, Style.SUB));
			box.revalidate();
			box.repaint();
			return;
		}

		// 1. 요약
		RoundPanel card = new RoundPanel(Style.BG, 14, false);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(new EmptyBorder(12, 14, 12, 14));
		card.add(new SplitBar(v.getGood(), v.getBad()));
		card.add(Box.createVerticalStrut(8));
		JPanel labels = new JPanel(new BorderLayout());
		labels.setOpaque(false);
		labels.setAlignmentX(LEFT_ALIGNMENT);
		labels.add(share("다 좋았어요", v.getGood(), v.getValid(), GOOD), BorderLayout.WEST);
		labels.add(share("아쉬웠어요", v.getBad(), v.getValid(), BAD), BorderLayout.EAST);
		labels.setMaximumSize(new Dimension(Integer.MAX_VALUE, labels.getPreferredSize().height));
		card.add(labels);
		String goodText = v.latestGoodText();
		if (goodText != null) {
			card.add(Box.createVerticalStrut(8));
			card.add(quote(goodText));
		}
		box.add(card);

		// 2. 불편 항목별
		if (!v.getItemCounts().isEmpty()) {
			box.add(Box.createVerticalStrut(20));
			box.add(Style.text("어떤 점이 아쉬웠나요?", 16, true, Style.INK));
			box.add(Box.createVerticalStrut(4));
			int i = 0;
			for (Map.Entry<String, Integer> en : v.getItemCounts().entrySet()) {
				if (i++ > 0) box.add(Style.divider());
				box.add(itemRow(v, en.getKey(), en.getValue()));
			}
		}
		box.revalidate();
		box.repaint();
	}

	// 항목 한 줄: 아이콘 | 이름, 막대 | 비율·건수. 아래에 정도별 건수와 가장 최근 글
	private JPanel itemRow(ShopVoices v, String item, int n) {
		JPanel row = new JPanel();
		row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
		row.setOpaque(false);
		row.setAlignmentX(LEFT_ALIGNMENT);
		row.setBorder(new EmptyBorder(12, 0, 12, 0));

		JPanel top = new JPanel(new BorderLayout(10, 0));
		top.setOpaque(false);
		top.setAlignmentX(LEFT_ALIGNMENT);
		top.add(new IconTile(item, Style.BG, BAD, 36), BorderLayout.WEST);
		JPanel mid = new JPanel();
		mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
		mid.setOpaque(false);
		mid.add(Style.text(item, 14, true, Style.INK));
		mid.add(Box.createVerticalStrut(5));
		mid.add(new SplitBar(n, v.getValid() - n, BAD, new Color(238, 239, 241)));
		top.add(mid, BorderLayout.CENTER);
		JPanel nums = new JPanel();
		nums.setLayout(new BoxLayout(nums, BoxLayout.Y_AXIS));
		nums.setOpaque(false);
		JLabel pct = Style.text(percent(n, v.getValid()) + "%", 16, true, Style.INK);
		pct.setAlignmentX(RIGHT_ALIGNMENT);
		JLabel cnt = Style.text(n + "건", 11, false, Style.SUB);
		cnt.setAlignmentX(RIGHT_ALIGNMENT);
		nums.add(pct);
		nums.add(cnt);
		top.add(nums, BorderLayout.EAST);
		top.setMaximumSize(new Dimension(Integer.MAX_VALUE, top.getPreferredSize().height));
		row.add(top);

		Map<String, Integer> levels = v.levelsOf(item);
		if (!levels.isEmpty()) {
			StringBuilder b = new StringBuilder();
			for (Map.Entry<String, Integer> l : levels.entrySet())
				b.append(b.length() > 0 ? " · " : "").append(l.getKey()).append(" ").append(l.getValue()).append("건");
			row.add(Box.createVerticalStrut(6));
			row.add(indent(Style.wrap(b.toString(), 12, false, Style.SUB)));
		}
		String text = v.latestTextFor(item);
		if (text != null) {
			row.add(Box.createVerticalStrut(6));
			row.add(indent(quote(text)));
		}
		return row;
	}

	// 아이콘 폭만큼 안쪽으로 들여서 항목 이름과 줄을 맞춘다
	private static JPanel indent(JComponent c) {
		JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		p.setAlignmentX(LEFT_ALIGNMENT);
		p.setBorder(new EmptyBorder(0, 46, 0, 0));
		p.add(c, BorderLayout.CENTER);
		return p;
	}

	private static JComponent quote(String text) {
		return Style.wrap("“" + text + "”", 13, false, Style.INK);
	}

	static int percent(int n, int total) {
		return total == 0 ? 0 : (int) Math.round(n * 100.0 / total);
	}

	// 비율과 건수 한 줄: "다 좋았어요 60% · 3건"
	static JPanel share(String name, int n, int total, Color color) {
		JPanel p = Style.row();
		p.add(Style.text(name + " ", 13, true, color));
		p.add(Style.text(percent(n, total) + "%", 15, true, Style.INK));
		p.add(Style.text(" · " + n + "건", 12, false, Style.SUB));
		return p;
	}

	// 막대 하나를 두 색으로 나눈다 (왼쪽 a, 오른쪽 b)
	static class SplitBar extends JComponent {
		private final int a, b;
		private final Color ca, cb;

		SplitBar(int a, int b) {
			this(a, b, GOOD, BAD);
		}

		SplitBar(int a, int b, Color ca, Color cb) {
			this.a = a;
			this.b = b;
			this.ca = ca;
			this.cb = cb;
			setPreferredSize(new Dimension(160, 10));
			setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
			setAlignmentX(LEFT_ALIGNMENT);
		}

		@Override protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int w = getWidth(), h = 10;
			g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, h, h));
			g2.setColor(cb);
			g2.fillRect(0, 0, w, h);
			int total = a + b;
			if (total > 0) {
				int x = (int) Math.round((double) a * w / total);
				g2.setColor(ca);
				g2.fillRect(0, 0, x, h);
				if (a > 0 && b > 0) {   // 두 색 사이에 흰 틈
					g2.setColor(Color.WHITE);
					g2.fillRect(x - 1, 0, 2, h);
				}
			}
			g2.dispose();
		}
	}
}
