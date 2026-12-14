import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 위치 설정 화면: 배달 앱처럼 현재 위치로 설정하거나, 주소를 검색하거나, 자주 가는 장소를 고른다.
// 시연에서는 GPS가 없으므로 "현재 위치로 설정"은 미리 정해 둔 주소로 바꿔 준다
public class LocationScreen extends JPanel {
	private AppFrame app;
	private JPanel listBox = new ScrollPanel();
	private JTextField searchField;
	private JLabel status = new JLabel(" ");

	// 고를 수 있는 장소: 이름, 주소
	private static final String[][] PLACES = {
		{"한성대학교 정문", "서울 성북구 삼선교로16길 116"},
		{"한성대입구역 2번 출구", "서울 성북구 삼선동1가"},
		{"성신여대입구역 1번 출구", "서울 성북구 동선동1가"},
		{"혜화역 4번 출구", "서울 종로구 명륜4가"},
		{"성북구청", "서울 성북구 보문로 168"},
	};

	LocationScreen(AppFrame app) {
		this.app = app;
		setLayout(new BorderLayout());
		setBackground(Color.WHITE);

		JPanel head = new JPanel();
		head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
		head.setBackground(Color.WHITE);
		head.setBorder(new EmptyBorder(6, 16, 12, 16));

		// 위쪽 줄: 뒤로 + 제목
		JPanel bar = new JPanel(new BorderLayout());
		bar.setOpaque(false);
		bar.setAlignmentX(LEFT_ALIGNMENT);
		JButton back = Style.circleButton("back");
		back.addActionListener(e -> app.showScreen("list"));
		JLabel title = new JLabel("위치 설정", SwingConstants.CENTER);
		title.setFont(Style.font(17, true));
		title.setForeground(Style.INK);
		JPanel spacer = new JPanel();
		spacer.setOpaque(false);
		spacer.setPreferredSize(new Dimension(38, 38));
		bar.add(back, BorderLayout.WEST);
		bar.add(title, BorderLayout.CENTER);
		bar.add(spacer, BorderLayout.EAST);
		bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, bar.getPreferredSize().height));
		head.add(bar);
		head.add(Box.createVerticalStrut(12));

		// 주소 검색칸
		RoundPanel search = new RoundPanel(Style.BG, 14, false);
		search.setLayout(new BorderLayout(8, 0));
		search.setBorder(new EmptyBorder(11, 14, 11, 14));
		search.add(Style.searchIcon(), BorderLayout.WEST);
		searchField = new JTextField() {
			@Override protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (getText().isEmpty()) {
					Graphics2D g2 = (Graphics2D) g.create();
					g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					g2.setColor(new Color(150, 156, 162));
					g2.setFont(getFont());
					FontMetrics fm = g2.getFontMetrics();
					g2.drawString("장소, 도로명, 건물명으로 검색", getInsets().left + 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
					g2.dispose();
				}
			}
		};
		searchField.setBorder(null);
		searchField.setOpaque(false);
		searchField.setFont(Style.font(14, false));
		searchField.addActionListener(e -> showPlaces(searchField.getText().trim()));
		search.add(searchField, BorderLayout.CENTER);
		search.setMaximumSize(new Dimension(Integer.MAX_VALUE, search.getPreferredSize().height));
		head.add(search);
		head.add(Box.createVerticalStrut(10));

		// 현재 위치로 설정 버튼
		RoundPanel gps = new RoundPanel(Color.WHITE, 14, false) {
			@Override protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(new Color(214, 219, 224));
				g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
				g2.dispose();
			}
		};
		gps.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 0));
		gps.setBorder(new EmptyBorder(11, 0, 11, 0));
		gps.add(new Crosshair());
		gps.add(Style.text("현재 위치로 설정", 14, true, Style.INK));
		gps.setMaximumSize(new Dimension(Integer.MAX_VALUE, gps.getPreferredSize().height));
		gps.pressableBy(gps);
		gps.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { useCurrentLocation(); }
		});
		head.add(gps);
		head.add(Box.createVerticalStrut(6));
		status.setFont(Style.font(12, false));
		status.setForeground(Style.SUB);
		status.setAlignmentX(LEFT_ALIGNMENT);
		head.add(status);
		add(head, BorderLayout.NORTH);

		listBox.setLayout(new BoxLayout(listBox, BoxLayout.Y_AXIS));
		listBox.setBackground(Color.WHITE);
		listBox.setBorder(new EmptyBorder(4, 16, 16, 16));
		JScrollPane sp = Style.scroll(listBox);
		sp.getViewport().setBackground(Color.WHITE);
		add(sp, BorderLayout.CENTER);
		showPlaces("");
	}

	// 화면을 열 때마다 검색칸과 안내 문구를 비운다
	void reset() {
		searchField.setText("");
		status.setText(" ");
		showPlaces("");
	}

	// 시연에는 GPS가 없으므로 잠깐 찾는 척한 뒤 정해 둔 위치로 바꾼다
	private void useCurrentLocation() {
		status.setText("현재 위치를 찾고 있어요…");
		Timer t = new Timer(700, e -> app.setPlace("내 위치 · 삼선교로16길"));
		t.setRepeats(false);
		t.start();
	}

	private void showPlaces(String key) {
		listBox.removeAll();
		listBox.add(Style.text(key.isEmpty() ? "자주 가는 장소" : "검색 결과", 13, true, Style.SUB));
		listBox.add(Box.createVerticalStrut(6));
		int n = 0;
		for (String[] p : PLACES) {
			if (!key.isEmpty() && !p[0].contains(key) && !p[1].contains(key)) continue;
			listBox.add(placeRow(p[0], p[1]));
			n++;
		}
		if (n == 0) listBox.add(Style.text("검색 결과가 없어요", 14, false, Style.SUB));
		listBox.revalidate();
		listBox.repaint();
	}

	private JPanel placeRow(String name, String addr) {
		RoundPanel row = new RoundPanel(Color.WHITE, 12, false);
		row.setLayout(new BorderLayout(12, 0));
		row.setBorder(new EmptyBorder(10, 4, 10, 4));
		row.add(new IconTile("위치", Style.BG, Style.SUB, 36), BorderLayout.WEST);
		JPanel t = new JPanel();
		t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
		t.setOpaque(false);
		t.add(Style.text(name, 15, true, Style.INK));
		t.add(Style.text(addr, 12, false, Style.SUB));
		row.add(t, BorderLayout.CENTER);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
		row.pressableBy(row);
		row.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.setPlace(name); }
		});
		return row;
	}

	// 현재 위치 아이콘: 원 + 십자 + 가운데 점
	private static class Crosshair extends JComponent {
		Crosshair() { setPreferredSize(new Dimension(18, 18)); }

		@Override protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(new Color(49, 130, 246));
			g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.drawOval(3, 3, 12, 12);
			g2.drawLine(9, 0, 9, 3); g2.drawLine(9, 15, 9, 18);
			g2.drawLine(0, 9, 3, 9); g2.drawLine(15, 9, 18, 9);
			g2.fillOval(7, 7, 4, 4);
			g2.dispose();
		}
	}
}
