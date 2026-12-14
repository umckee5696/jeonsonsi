import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 불편 항목 아래의 "요즘은 어때요?" 칸: 최근 손님이 세 버튼 중 하나를 고른다.
// 외부 리뷰 건수, 전손시 리뷰와는 따로 세고, 경험치도 주지 않는다 (아무 가게에나 누를 수 있으므로)
class VotePanel extends JPanel {
	static final Color NOW = new Color(232, 74, 38);       // 지금도 그래요: 붉은 주황
	static final Color GOOD = new Color(134, 142, 150);    // 저는 좋았어요: 중립 회색
	static final Color BETTER = new Color(0, 168, 84);     // 최근에 나아졌어요: 초록

	private static final String[] LABELS = Votes.LABELS;
	private static final Color[] COLORS = {NOW, GOOD, BETTER};

	private final Votes votes;           // 이 식당·항목의 숫자 (AppState가 갖고 있다)
	private final AppState state;
	private final String shopId, item;
	private final AppFrame app;          // 저장에 실패하면 안내를 띄워 달라고 부탁할 창
	private final Bar bar = new Bar();
	private final JLabel totalLabel;
	private final Choice[] buttons = new Choice[3];

	VotePanel(AppState state, String shopId, String item, AppFrame app) {
		this.state = state;
		this.shopId = shopId;
		this.item = item;
		this.votes = state.votesOf(shopId, item);
		this.app = app;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);
		setAlignmentX(LEFT_ALIGNMENT);
		setBorder(new EmptyBorder(14, 0, 0, 0));

		JPanel heading = Style.row();
		heading.add(Style.text("요즘은 어때요?", 14, true, Style.INK));
		heading.add(Box.createHorizontalStrut(8));
		totalLabel = Style.text("", 11, false, Style.SUB);
		heading.add(totalLabel);
		add(heading);
		add(Box.createVerticalStrut(8));
		add(bar);
		add(Box.createVerticalStrut(10));

		JPanel row = new JPanel(new GridLayout(1, 3, 6, 0));
		row.setOpaque(false);
		row.setAlignmentX(LEFT_ALIGNMENT);
		for (int i = 0; i < 3; i++) {
			buttons[i] = new Choice(i);
			row.add(buttons[i]);
		}
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
		add(row);
		refresh();
	}

	// 선택과 저장은 AppState가 한다. 바뀌었을 때만 다시 그린다 (같은 버튼을 다시 누르면 그대로)
	private void choose(int i) {
		try {
			if (!state.chooseVote(shopId, item, i)) return;
			app.playSave();
		} catch (java.io.IOException e) {
			app.showToast("투표를 저장하지 못했어요. 다시 눌러 주세요");
		} catch (IllegalStateException e) {
			app.requireLogin();   // 둘러보기 중에는 투표할 수 없다
		}
		refresh();
	}

	private void refresh() {
		totalLabel.setText(votes.getTotal() + "명 참여");
		bar.repaint();
		for (Choice b : buttons) b.repaint();
	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	// 막대 하나를 세 색으로 나눈다
	private class Bar extends JComponent {
		Bar() {
			setPreferredSize(new Dimension(160, 10));
			setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
			setAlignmentX(LEFT_ALIGNMENT);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int w = getWidth(), h = 10;
			g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, h, h));
			g2.setColor(new Color(238, 239, 241));
			g2.fillRect(0, 0, w, h);
			int total = votes.getTotal();
			if (total > 0) {
				int x = 0, sum = 0;
				for (int i = 0; i < 3; i++) {
					sum += votes.getCount(i);
					int end = (int) Math.round((double) sum * w / total);
					g2.setColor(COLORS[i]);
					g2.fillRect(x, 0, end - x, h);
					if (i < 2 && votes.getCount(i) > 0 && end < w) {   // 색 사이에 흰 틈을 둬 경계가 보이게 한다
						g2.setColor(Color.WHITE);
						g2.fillRect(end - 1, 0, 2, h);
					}
					x = end;
				}
			}
			g2.dispose();
		}
	}

	// 버튼 하나: 위에 아이콘, 아래에 글. 고르면 연한 색 바탕과 색 테두리로 바뀐다
	private class Choice extends JComponent {
		private final int index;

		Choice(int index) {
			this.index = index;
			setPreferredSize(new Dimension(96, 58));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter() {
				@Override public void mouseClicked(MouseEvent e) { choose(index); }
			});
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			Color c = COLORS[index];
			boolean on = votes.getChosen() == index;
			int w = getWidth(), h = getHeight();
			g2.setColor(on ? soft(c) : Color.WHITE);
			g2.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
			g2.setColor(on ? c : new Color(229, 232, 235));
			g2.setStroke(new BasicStroke(on ? 1.6f : 1f));
			g2.drawRoundRect(1, 1, w - 3, h - 3, 14, 14);

			// 아이콘: 색 원 안에 흰 선으로 그린다
			String count = votes.getCount(index) + "명";
			g2.setFont(Style.font(14, true));
			FontMetrics numbers = g2.getFontMetrics();
			int d = 20, gap = 5, cy = 18;
			int cx = (w - gap - numbers.stringWidth(count)) / 2;
			g2.setColor(Style.INK);
			g2.drawString(count, cx + d / 2 + gap, cy + (numbers.getAscent() - numbers.getDescent()) / 2);
			g2.setColor(c);
			g2.fillOval(cx - d / 2, cy - d / 2, d, d);
			g2.setColor(Color.WHITE);
			g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			if (index == 0) {             // 느낌표
				g2.drawLine(cx, cy - 5, cx, cy + 1);
				g2.fillOval(cx - 1, cy + 3, 3, 3);
			} else if (index == 1) {      // 체크
				g2.drawPolyline(new int[] {cx - 5, cx - 1, cx + 5}, new int[] {cy, cy + 4, cy - 3}, 3);
			} else {                      // 위쪽 화살표
				g2.drawLine(cx, cy + 5, cx, cy - 4);
				g2.drawPolyline(new int[] {cx - 4, cx, cx + 4}, new int[] {cy, cy - 4, cy}, 3);
			}

			// 글: 칸보다 넓으면 글자 크기를 줄인다
			int size = 12;
			Font f = Style.font(size, true);
			while (g2.getFontMetrics(f).stringWidth(LABELS[index]) > w - 6 && size > 9)
				f = Style.font(--size, true);
			g2.setFont(f);
			g2.setColor(on ? c.darker() : Style.INK);
			FontMetrics fm = g2.getFontMetrics();
			g2.drawString(LABELS[index], (w - fm.stringWidth(LABELS[index])) / 2, h - 11);
			g2.dispose();
		}

		private Color soft(Color c) {
			return new Color(255 - (255 - c.getRed()) / 8, 255 - (255 - c.getGreen()) / 8, 255 - (255 - c.getBlue()) / 8);
		}
	}
}
