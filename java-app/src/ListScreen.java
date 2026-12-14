import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 목록 화면: 현재 위치 주변 식당을 카드로 보여 주고, 이름으로 검색한다
public class ListScreen extends JPanel {
	private AppFrame app;                                  // 카드를 누르면 상세 화면을 열어 달라고 부탁할 창
	private RestaurantList list;                           // 식당 전체 (고르기·검색·정렬은 여기서 한다)
	static final Color HEAD_BG = new Color(255, 233, 210);   // 머리 바탕: 밝지만 주황 기운이 분명한 살구색
	private static final Color HEAD_DEEP = new Color(255, 190, 128);  // 시트 바로 위의 선명한 주황
	private JLabel placeLabel = Style.text("한성대학교 정문", 17, true, Style.INK);   // 지금 기준 위치
	private JPanel listBox = new ScrollPanel();
	private int sortMode = 0;                              // RestaurantList.SORTS 중 지금 고른 번호
	private ArrayList<Restaurant> current = new ArrayList<>();  // 지금 목록에 보이는 식당 (검색 결과 포함)
	// 비어 있을 때 왼쪽에 안내 글자를 보여 주는 검색 칸
	private JTextField searchField = new JTextField() {
		@Override protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			if (getText().isEmpty()) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g2.setColor(new Color(150, 156, 152));
				g2.setFont(getFont());
				Insets in = getInsets();
				FontMetrics fm = g2.getFontMetrics();
				g2.drawString("식당 이름으로 검색", in.left + 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
				g2.dispose();
			}
		}
	};

	ListScreen(AppFrame app, RestaurantList list) {
		this.app = app;
		this.list = list;

		setLayout(new BorderLayout());
		setBackground(Style.BG);

		// 머리: 배달 앱처럼 위쪽만 연한 민트 바탕, 아래 목록은 흰 시트가 둥글게 올라와 덮는다
		JPanel head = new JPanel();
		head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
		head.setOpaque(false);
		head.setBorder(new EmptyBorder(8, 20, 0, 20));
		// 머리 글 + 폭 전체를 덮는 시트 윗부분. 바탕은 한 가지 색이고, 시트 바로 위 구간만 점점 진해진다
		JPanel headWrap = new JPanel(new BorderLayout()) {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				int h = getHeight(), fade = h - 70;
				g2.setColor(HEAD_BG);
				g2.fillRect(0, 0, getWidth(), fade);
				g2.setPaint(new GradientPaint(0, fade, HEAD_BG, 0, h, HEAD_DEEP));
				g2.fillRect(0, fade, getWidth(), h - fade);
				g2.dispose();
			}
		};

		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.setAlignmentX(LEFT_ALIGNMENT);
		JPanel where = new JPanel();
		where.setLayout(new BoxLayout(where, BoxLayout.Y_AXIS));
		where.setOpaque(false);
		where.add(Style.text("반경 1km 안의 식당", 11, false, Style.SUB));
		// 주소 + ⌄ : 누르면 위치 설정 화면이 열린다 (배달 앱의 주소 선택처럼)
		JPanel placeRow = Style.row();
		placeRow.add(placeLabel);
		placeRow.add(Box.createHorizontalStrut(4));
		placeRow.add(new Chevron(Chevron.Dir.DOWN, Style.INK));
		placeRow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		placeRow.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.openLocation(); }
		});
		where.add(placeRow);
		top.add(where, BorderLayout.WEST);
		AccountIcon account = new AccountIcon(new Color(214, 232, 250), Color.WHITE, 32, loadIcon("items/profile.png"));
		// 그림은 작아도 누르는 영역은 44로 둔다
		JPanel accountArea = new JPanel(new GridBagLayout());
		accountArea.setOpaque(false);
		accountArea.setPreferredSize(new Dimension(44, 44));
		GridBagConstraints ac = new GridBagConstraints();
		ac.weightx = 1;
		ac.anchor = GridBagConstraints.EAST;
		accountArea.add(account, ac);
		accountArea.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		accountArea.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) {
				JOptionPane.showMessageDialog(ListScreen.this, "시연 화면에서는 계정 기능을 지원하지 않아요.");
			}
		});
		top.add(accountArea, BorderLayout.EAST);
		top.setMaximumSize(new Dimension(Integer.MAX_VALUE, top.getPreferredSize().height));
		head.add(top);
		head.add(Box.createVerticalStrut(14));
		head.add(Style.wrap("가기 전에,<br>불편한 점부터 확인하세요", 22, true, Style.INK));
		head.add(Box.createVerticalStrut(12));

		// 둥근 검색창: 엔터로 검색한다
		RoundPanel search = new RoundPanel(Color.WHITE, 46, false) {
			@Override protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(Style.INK);
				g2.setStroke(new BasicStroke(1.4f));
				g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, getHeight() - 3, getHeight() - 3);
				g2.dispose();
			}
		};
		search.setLayout(new BorderLayout(8, 0));
		search.setBorder(new EmptyBorder(11, 16, 11, 16));
		search.add(Style.searchIcon(), BorderLayout.WEST);
		searchField.setBorder(null);
		searchField.setOpaque(false);
		searchField.setFont(Style.font(14, false));
		searchField.setToolTipText("식당 이름을 입력하고 엔터");
		searchField.addActionListener(e -> search());
		search.add(searchField, BorderLayout.CENTER);
		search.setMaximumSize(new Dimension(Integer.MAX_VALUE, search.getPreferredSize().height));
		head.add(search);
		head.add(Box.createVerticalStrut(18));
		// 흰 시트의 둥근 윗부분
		JComponent sheetTop = new JComponent() {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(Color.WHITE);
				g2.fillRoundRect(0, 0, getWidth(), getHeight() + 30, 44, 44);
				g2.dispose();
			}
		};
		sheetTop.setPreferredSize(new Dimension(10, 20));
		sheetTop.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
		sheetTop.setAlignmentX(LEFT_ALIGNMENT);
		headWrap.add(head, BorderLayout.CENTER);
		headWrap.add(sheetTop, BorderLayout.SOUTH);
		add(headWrap, BorderLayout.NORTH);

		listBox.setLayout(new BoxLayout(listBox, BoxLayout.Y_AXIS));
		listBox.setBackground(Color.WHITE);
		listBox.setBorder(new EmptyBorder(0, 20, 16, 20));
		JScrollPane sp = Style.scroll(listBox);
		sp.getViewport().setBackground(Color.WHITE);
		add(sp, BorderLayout.CENTER);
		showList(list.getShown());   // 분석한 방문 리뷰가 50건 미만인 식당은 빼고 보여 준다
	}

	private void showList(ArrayList<Restaurant> items) {
		current = items;
		items = list.sorted(items, sortMode);
		listBox.removeAll();
		JPanel title = new JPanel(new BorderLayout());
		title.setOpaque(false);
		title.setAlignmentX(LEFT_ALIGNMENT);
		title.add(Style.text("주변 식당 " + items.size() + "곳", 17, true, Style.INK), BorderLayout.WEST);
		title.add(sortButton(), BorderLayout.EAST);
		title.setMaximumSize(new Dimension(Integer.MAX_VALUE, title.getPreferredSize().height));
		listBox.add(title);
		listBox.add(Box.createVerticalStrut(10));
		if (items.isEmpty())
			listBox.add(Style.text("검색 결과가 없어요", 14, false, Style.SUB));
		for (int i = 0; i < items.size(); i++) {
			if (i > 0) listBox.add(Style.divider());
			listBox.add(restaurantCard(items.get(i)));
		}
		listBox.add(Box.createVerticalStrut(12));
		listBox.add(Style.wrap("리뷰 50개 미만 식당 " + list.getHiddenCount() + "곳은 숨겼어요. 식당·수치·리뷰는 가상 데이터예요.<br>아이콘: Thiings (thiings.co)", 11, false, Style.SUB));
		listBox.revalidate();
		listBox.repaint();
		SwingUtilities.invokeLater(() -> { listBox.revalidate(); listBox.repaint(); });
	}

	// 지금 정렬 이름 + ⌄ : 누르면 정렬 메뉴가 열린다
	private JPanel sortButton() {
		JPanel b = Style.row();
		b.add(Style.text(RestaurantList.SORTS[sortMode], 13, true, Style.INK));
		b.add(Box.createHorizontalStrut(2));
		b.add(new Chevron(Chevron.Dir.DOWN, Style.INK));
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { showSortMenu(b); }
		});
		return b;
	}

	private void showSortMenu(JComponent anchor) {
		JPopupMenu menu = new JPopupMenu();
		menu.setBackground(Color.WHITE);
		menu.setBorder(new javax.swing.border.LineBorder(new Color(225, 228, 232), 1, true));
		for (int i = 0; i < RestaurantList.SORTS.length; i++) {
			final int mode = i;
			JMenuItem item = new JMenuItem(RestaurantList.SORTS[i]);
			item.setFont(Style.font(14, i == sortMode));
			item.setForeground(Style.INK);
			item.setBackground(Color.WHITE);
			item.setBorder(new EmptyBorder(9, 0, 9, 18));
			item.addActionListener(e -> {
				sortMode = mode;
				showList(current);
			});
			menu.add(item);
		}
		Dimension d = menu.getPreferredSize();
		menu.show(anchor, anchor.getWidth() - d.width, anchor.getHeight() + 4);
	}

	// 업종별 아이콘 칸 색
	private Color[] tileColors(String category) {
		switch (category) {
			case "한식": return new Color[] { new Color(255, 236, 222), new Color(214, 100, 40) };
			case "양식": return new Color[] { new Color(228, 236, 255), new Color(60, 90, 200) };
			default:     return new Color[] { new Color(255, 232, 240), new Color(200, 60, 110) };
		}
	}

	// icons 폴더의 그림을 읽는다. 없으면 null (그림 대신 글자나 선 그림으로 표시)
	private Image loadIcon(String file) {
		try {
			return javax.imageio.ImageIO.read(AppPath.file("icons", file));
		} catch (java.io.IOException e) {
			return null;
		}
	}

	private Image categoryImage(String category) {
		return loadIcon(category.equals("한식") ? "food_korean.jpg" : category.equals("양식") ? "food_western.jpg" : "food_snack.jpg");
	}

	// 가게 한 줄: 큰 사진 + 이름 / 업종·거리 / 단점 리뷰 수 / 배지 하나. 박스 없이 얇은 선으로만 나눈다
	private JPanel restaurantCard(Restaurant r) {
		RoundPanel c = new RoundPanel(Color.WHITE, 0, false);
		c.setLayout(new BorderLayout(12, 0));
		c.setBorder(new EmptyBorder(13, 0, 13, 0));
		c.pressableBy(c);

		Color[] tc = tileColors(r.getCategory());
		Image img = r.getPhoto() != null ? loadIcon(r.getPhoto()) : categoryImage(r.getCategory());
		if (img != null)
			c.add(new ImageTile(img, tc[0], 84), BorderLayout.WEST);
		else
			c.add(new LetterTile(r.getCategory().substring(0, 1), tc[0], tc[1], Style.font(16, true), 84), BorderLayout.WEST);

		TabData vt = r.getVisit();
		ArrayList<Weakness> more = vt.getMore();
		JPanel body = new JPanel();
		body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
		body.setOpaque(false);
		body.add(Style.text(r.getName(), 16, true, Style.INK));
		body.add(Box.createVerticalStrut(3));
		body.add(Style.text(r.getCategory() + " · " + r.getDistance() + "m · 리뷰 " + vt.getAnalyzed() + "건", 12, false, Style.SUB));
		body.add(Box.createVerticalStrut(1));
		JPanel cnt = Style.row();
		cnt.add(Style.text("불편 리뷰 비율 ", 12, false, Style.SUB));
		cnt.add(Style.text(vt.getRate() + "%", 12, true, more.isEmpty() ? Style.INK : Level.MORE.getColor()));
		body.add(cnt);
		body.add(Box.createVerticalStrut(6));
		if (more.isEmpty())
			body.add(new Pill("주변보다 많은 불편한 점 없음", Level.LESS.getColor(), Level.LESS.getSoft(), Style.font(11, true)));
		else {
			// 주변과 차이가 가장 큰 불만 하나 + 나머지 개수
			Weakness top = vt.getTopMore();
			String extra = more.size() > 1 ? " 외 " + (more.size() - 1) + "개" : "";
			body.add(new Pill(top.getComplaint() + extra + " 리뷰 많음", Level.MORE.getColor(), Level.MORE.getSoft(), Style.font(11, true)));
		}
		c.add(body, BorderLayout.CENTER);

		c.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.openDetail(r); }
		});
		return c;
	}

	// 위치 설정 화면에서 고른 장소를 머리에 표시한다 (시연 데이터는 같은 식당 목록을 쓴다)
	void setPlace(String name) {
		placeLabel.setText(name);
	}

	private void search() {
		showList(list.search(searchField.getText().trim()));
	}
}
