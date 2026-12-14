import java.awt.*;
import javax.swing.*;

// 앱 전체가 함께 쓰는 색, 글꼴, 자주 쓰는 화면 조각을 모아 둔 클래스 (모두 static)
public class Style {
	static final Color BG = new Color(255, 248, 241);           // 연한 면 바탕 (회색 대신 따뜻한 크림색)
	static final Color INK = new Color(25, 31, 40);             // 제목·본문 글자 (#191F28)
	static final Color SUB = new Color(107, 118, 132);          // 보조 글자 (#6B7684)
	static final Color BRAND = new Color(245, 110, 0);          // 대표 주황
	static final Color BRAND_LIGHT = new Color(48, 150, 108);
	static final Color BRAND_SOFT = new Color(255, 241, 228);

	// 글꼴: fonts 폴더의 Pretendard(OFL)를 읽는다. 없으면 맥 기본 한글 글꼴
	private static final Font REGULAR = load("Pretendard-Regular.ttf");
	private static final Font SEMIBOLD = load("Pretendard-SemiBold.ttf");
	private static final Font BOLD = load("Pretendard-Bold.ttf");

	private static Font load(String file) {
		try {
			return Font.createFont(Font.TRUETYPE_FONT, AppPath.file("fonts", file));
		} catch (Exception e) {
			return null;
		}
	}

	// 굵은 글씨는 큰 제목(18 이상)만 Bold, 나머지는 SemiBold로 해서 덜 무겁게 보이게 한다
	static Font font(int size, boolean bold) {
		Font base = !bold ? REGULAR : size >= 18 ? BOLD : SEMIBOLD;
		if (base == null) return new Font("Apple SD Gothic Neo", bold ? Font.BOLD : Font.PLAIN, size);
		return base.deriveFont((float) size);
	}

	// 검색창 돋보기: 글꼴에 없는 기호라서 직접 그린다
	static JComponent searchIcon() {
		JComponent c = new JComponent() {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(SUB);
				g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				int cy = getHeight() / 2;
				g2.drawOval(1, cy - 7, 11, 11);
				g2.drawLine(10, cy + 2, 15, cy + 7);
				g2.dispose();
			}
		};
		c.setPreferredSize(new Dimension(17, 18));
		return c;
	}

	// 항목 사이에만 넣는 얇은 연회색 선
	static JComponent divider() {
		JComponent d = new JComponent() {
			@Override protected void paintComponent(Graphics g) {
				g.setColor(new Color(238, 240, 243));
				g.fillRect(0, 0, getWidth(), 1);
			}
		};
		d.setPreferredSize(new Dimension(10, 1));
		d.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
		d.setAlignmentX(Component.LEFT_ALIGNMENT);
		return d;
	}

	// 묶음 사이를 끊는 굵은 연회색 띠. 바깥 여백(side)만큼 양옆으로 넓혀 화면 끝까지 닿게 한다
	static JComponent sectionBand(int side) {
		JComponent b = new JComponent() {
			@Override public void setBounds(int x, int y, int w, int h) {
				super.setBounds(x - side, y, w + side * 2, h);
			}
			@Override protected void paintComponent(Graphics g) {
				g.setColor(new Color(242, 244, 246));
				g.fillRect(0, 0, getWidth(), getHeight());
			}
		};
		b.setPreferredSize(new Dimension(10, 8));
		b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
		b.setAlignmentX(Component.LEFT_ALIGNMENT);
		return b;
	}

	static JLabel text(String s, int size, boolean bold, Color color) {
		JLabel l = new JLabel(s);
		l.setFont(font(size, bold));
		l.setForeground(color);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	// 놓인 자리의 폭에 맞춰 줄이 바뀌는 글 (<br>은 줄바꿈)
	static WrapText wrap(String s, int size, boolean bold, Color color) {
		return new WrapText(s.replace("<br>", "\n"), font(size, bold), color);
	}

	static JPanel row() {
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
		p.setOpaque(false);
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	static JButton circleButton(String mark) {
		JButton b = new MotionButton() {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2;
				g2.setColor(Color.WHITE);
				g2.fillOval(3, 3, w - 7, h - 7);
				g2.setColor(INK);
				g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				if (mark.equals("back")) {
					g2.drawLine(cx + 3, cy - 6, cx - 3, cy);
					g2.drawLine(cx - 3, cy, cx + 3, cy + 6);
				} else {
					// 지도 핀: 원 + 아래 꼭짓점
					g2.drawOval(cx - 6, cy - 9, 12, 12);
					g2.drawLine(cx - 5, cy, cx, cy + 8);
					g2.drawLine(cx + 5, cy, cx, cy + 8);
					g2.fillOval(cx - 2, cy - 5, 4, 4);
				}
				g2.dispose();
			}
		};
		b.setPreferredSize(new Dimension(38, 38));
		b.setBorderPainted(false);
		b.setContentAreaFilled(false);
		b.setFocusPainted(false);
		b.setMargin(new Insets(0, 0, 0, 0));
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return b;
	}

	// 휴대폰 앱처럼 스크롤바를 숨기고, 휠 스크롤은 그대로 둔다
	static JScrollPane scroll(JPanel content) {
		JScrollPane sp = new JScrollPane(content, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(null);
		sp.getViewport().setBackground(BG);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
		sp.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0));
		return sp;
	}

	static JLayer<JScrollPane> fadeTop(JScrollPane sp, Color bg, int limit) {
		return fadeTop(sp, () -> bg, limit);
	}

	static JLayer<JScrollPane> fadeTop(JScrollPane sp, java.util.function.Supplier<Color> color, int limit) {
		JViewport viewport = sp.getViewport();
		JLayer<JScrollPane> layer = new JLayer<>(sp, new javax.swing.plaf.LayerUI<JScrollPane>() {
			@Override public void paint(Graphics g, JComponent c) {
				super.paint(g, c);
				int height = Math.min(limit, viewport.getViewPosition().y);
				if (height <= 0) return;
				Graphics2D ctx = (Graphics2D) g.create();
				Color bg = color.get();
				Color clear = new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 0);
				ctx.setPaint(new GradientPaint(0, 0, bg, 0, height, clear));
				ctx.fillRect(0, 0, viewport.getWidth(), height);
				ctx.dispose();
			}
		});
		viewport.addChangeListener(e -> layer.repaint(0, 0, layer.getWidth(), limit));
		return layer;
	}
}
