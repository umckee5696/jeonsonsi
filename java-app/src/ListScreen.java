import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 목록 화면: 한성대학교 정문~한성대입구역 2번 출구 큰길 좌우 200m의 식당을 카드로 보여 주고, 이름으로 검색한다.
// 서비스 범위는 이 한 곳으로 고정한다.
// 위에는 내 정령(누르면 정령과 기록)과 '정령의 지도'로 가는 줄이 있다
public class ListScreen extends JPanel {
	private AppFrame app;                                  // 카드를 누르면 상세 화면을 열어 달라고 부탁할 창
	private AppState state;                                // 공통 상태 (식당 목록, 내 기록)
	private RestaurantList list;                           // 식당 전체 (고르기·검색·정렬은 여기서 한다)
	private final SpiritAvatar avatar;
	private final JLabel mapLine = Style.text(" ", 13, true, Style.INK);
	static final Color HEAD_BG = new Color(255, 233, 210);   // 머리 바탕: 밝지만 주황 기운이 분명한 살구색
	private static final Color HEAD_DEEP = new Color(255, 190, 128);  // 시트 바로 위의 선명한 주황
	private JPanel listBox = new ScrollPanel();
	private int sortMode = 0;                              // RestaurantList.SORTS 중 지금 고른 번호
	private String group;                                  // 고른 종류 칩 (null이면 전체)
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

	ListScreen(AppFrame app, AppState state) {
		this.app = app;
		this.state = state;
		this.list = state.getList();
		this.avatar = SpiritAvatar.home(state);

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

		JPanel top = new JPanel(new BorderLayout(8, 0));
		top.setOpaque(false);
		top.setAlignmentX(LEFT_ALIGNMENT);
		Box intro = Box.createVerticalBox();
		JButton where = new MotionButton();
		where.setContentAreaFilled(false);
		where.setBorder(BorderFactory.createEmptyBorder());
		where.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		where.getAccessibleContext().setAccessibleName("한성대학교 · 학교 변경");
		where.addActionListener(e -> app.showScreen("school"));
		where.setLayout(new BoxLayout(where, BoxLayout.Y_AXIS));
		where.setOpaque(false);
		where.add(Style.text("정문 ~ 한성대입구역 2번 출구 · 큰길 좌우 200m", 11, false, Style.SUB));
		JPanel school = Style.row();
		school.setAlignmentX(LEFT_ALIGNMENT);
		school.add(new JLabel(SchoolScreen.mark("hansung.jpg", 22)));
		school.add(Box.createHorizontalStrut(5));
		school.add(Style.text("한성대학교", 17, true, Style.INK));
		school.add(Box.createHorizontalStrut(5));
		school.add(new Chevron(Chevron.Dir.DOWN, Style.INK));
		where.add(school);
		Dimension schoolSize = where.getLayout().preferredLayoutSize(where);
		schoolSize.height = Math.max(44, schoolSize.height);
		where.setPreferredSize(schoolSize);
		where.setMaximumSize(schoolSize);
		where.setAlignmentX(LEFT_ALIGNMENT);
		intro.add(where);
		intro.add(Box.createVerticalStrut(14));
		intro.add(Style.wrap("학교 주변 식당,<br>아쉬운 점부터 확인해요", 22, true, Style.INK));
		top.add(intro, BorderLayout.CENTER);
		// 프로필 자리: 내 정령. 누르면 정령과 내 기록을 본다
		avatar.enableHover();
		avatar.setToolTipText("내 정령과 기록 (로그인하지 않았으면 로그인 안내)");
		avatar.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.openSpirit(); }
		});
		// 학교와 제목 옆의 여백을 함께 써서 정령이 커져도 검색창은 밀리지 않는다.
		Box profile = Box.createVerticalBox();
		profile.add(avatar);
		profile.add(Box.createVerticalGlue());
		top.add(profile, BorderLayout.EAST);
		top.setMaximumSize(new Dimension(Integer.MAX_VALUE, top.getPreferredSize().height));
		head.add(top);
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
		head.add(Box.createVerticalStrut(10));
		// 정령의 지도로 가는 줄: 불 켜진 가게 수를 함께 보여 준다
		head.add(mapShortcut(app, mapLine));
		head.add(Box.createVerticalStrut(14));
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
		add(Style.fadeTop(sp, Color.WHITE, 22), BorderLayout.CENTER);
		showList(list.search(""));   // 리뷰가 적은 식당도 모두 보여 준다
		state.addListener(() -> refresh());
		refresh();
	}

	// 기록이 바뀌면 지도 줄과 카드의 불 표시를 새로 그린다
	private void refresh() {
		ProgressService p = state.progress();
		mapLine.setText("정령의 지도 · 불 켜진 가게 " + p.getLitCount() + "곳");
		avatar.repaint();
		showList(current);
	}

	private void showList(ArrayList<Restaurant> items) {
		current = items;
		// 종류 칩으로 고른 묶음만 남긴다 (검색·정렬은 그 안에서 그대로)
		ArrayList<Restaurant> picked = new ArrayList<>();
		for (Restaurant r : items) if (group == null || r.getGroup().equals(group)) picked.add(r);
		Map<Restaurant, ShopVoices> voices = new HashMap<>();
		for (Restaurant r : picked) voices.put(r, state.voicesOf(r.getId()));
		items = list.sorted(picked, sortMode, voices);
		int minimum = RestaurantList.minimum(sortMode);
		listBox.removeAll();
		JPanel title = new JPanel(new BorderLayout());
		title.setOpaque(false);
		title.setAlignmentX(LEFT_ALIGNMENT);
		JPanel heading = Style.row();
		heading.add(Style.text(group == null ? "주변 식당" : group, 16, true, Style.INK));
		heading.add(Box.createHorizontalStrut(6));
		heading.add(Style.text(items.size() + "곳", 14, true, Style.SUB));
		title.add(heading, BorderLayout.WEST);
		title.add(sortButton(), BorderLayout.EAST);
		title.setMaximumSize(new Dimension(Integer.MAX_VALUE, title.getPreferredSize().height));
		listBox.add(title);
		listBox.add(Box.createVerticalStrut(10));
		listBox.add(groupChips());
		listBox.add(Box.createVerticalStrut(8));
		if (items.isEmpty())
			listBox.add(Style.text(group == null ? "검색 결과가 없어요" : "이 종류의 식당이 없어요", 14, false, Style.SUB));
		for (int i = 0; i < items.size(); i++) {
			if (i > 0) listBox.add(Style.divider());
			if (RestaurantList.byRate(sortMode) && RestaurantList.count(items.get(i), sortMode, voices) < minimum
					&& (i == 0 || RestaurantList.count(items.get(i-1), sortMode, voices) >= minimum)) {
				listBox.add(Box.createVerticalStrut(10));
				listBox.add(Style.text((RestaurantList.guest(sortMode) ? "정령들의 후기 " : "분석 리뷰 ") + minimum + "건 미만", 13, true, Style.SUB));
			}
			listBox.add(restaurantCard(items.get(i), voices.get(items.get(i))));
		}
		listBox.add(Box.createVerticalStrut(12));
		listBox.add(Style.wrap((state.isRealData() ? "네이버 후기는 네이버 플레이스 방문자 리뷰 중 이 앱이 분석한 후기예요."
				: "식당·리뷰·수치는 모두 시연용 가상 데이터예요.") + "<br>정령들의 후기에는 시연용 데이터가 포함돼요.<br>음식 그림은 업종별 대표 이미지예요.<br>아이콘: Thiings (thiings.co)", 11, false, Style.SUB));
		listBox.revalidate();
		listBox.repaint();
		SwingUtilities.invokeLater(() -> { listBox.revalidate(); listBox.repaint(); });
	}

	private int chipOffset;

	// 목록을 다시 그려도 보고 있던 분류 위치를 유지한다.
	private JPanel groupChips() {
		java.util.List<String> names = new java.util.ArrayList<>();
		names.add("전체");
		for (String g : Restaurant.GROUPS)
			for (Restaurant r : list.getAll()) if (r.getGroup().equals(g)) { names.add(g); break; }
		JPanel grid = new JPanel(new GridLayout(1, 0, 6, 0));
		grid.setOpaque(true);
		grid.setBackground(Color.WHITE);
		grid.setAlignmentX(LEFT_ALIGNMENT);
		JViewport strip = new JViewport() {
			@Override protected void paintChildren(Graphics g) {
				super.paintChildren(g);
				int x = getViewPosition().x, w = getWidth(), h = getHeight();
				int left = Math.min(18, x);
				int right = Math.min(18, grid.getWidth() - x - w);
				Graphics2D ctx = (Graphics2D) g.create();
				Color clear = new Color(255, 255, 255, 0);
				if (left > 0) {
					ctx.setPaint(new GradientPaint(0, 0, Color.WHITE, left, 0, clear));
					ctx.fillRect(0, 0, left, h);
				}
				if (right > 0) {
					ctx.setPaint(new GradientPaint(w - right, 0, clear, w, 0, Color.WHITE));
					ctx.fillRect(w - right, 0, right, h);
				}
				ctx.dispose();
			}
			@Override protected boolean isPaintingOrigin() { return true; }
		};
		// 드래그와 호버가 겹칠 때 이전 위치의 픽셀을 복사하지 않는다.
		strip.setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
		strip.setOpaque(true);
		strip.setBackground(Color.WHITE);
		strip.setView(grid);
		java.util.function.IntConsumer move = x -> {
			chipOffset = Math.max(0, Math.min(x, grid.getPreferredSize().width - strip.getWidth()));
			strip.setViewPosition(new Point(chipOffset, 0));
			strip.repaint();
		};
		strip.addMouseWheelListener(e -> {
			move.accept(chipOffset + (int)Math.round(e.getPreciseWheelRotation() * 44));
			e.consume();
		});
		for (String g : names) {
			boolean on = g.equals("전체") ? group == null : g.equals(group);
			JLabel chip = new JLabel(g, SwingConstants.CENTER) {
				private final Hover hover = Hover.track(this, this);
				@Override protected void paintComponent(Graphics gr) {
					Graphics2D g2 = (Graphics2D) gr.create();
					g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
					g2.setColor(hover.tint(on ? Style.INK : Color.WHITE));
					g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
					if (!on) {
						g2.setColor(new Color(222, 226, 230));
						g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
					}
					g2.dispose();
					super.paintComponent(gr);
				}
			};
			chip.setFont(Style.font(12, true));
			chip.setForeground(on ? Color.WHITE : Style.INK);
			chip.setPreferredSize(new Dimension(50, 30));
			chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			MouseAdapter gesture = new MouseAdapter() {
				int start, offset;
				boolean dragged;
				@Override public void mousePressed(MouseEvent e) {
					start = e.getXOnScreen();
					offset = chipOffset;
					dragged = false;
				}
				@Override public void mouseDragged(MouseEvent e) {
					int delta = start - e.getXOnScreen();
					if (Math.abs(delta) > 3) dragged = true;
					if (dragged) move.accept(offset + delta);
				}
				@Override public void mouseClicked(MouseEvent e) {
					if (dragged) return;
					group = g.equals("전체") || g.equals(group) ? null : g;
					showList(current);
				}
			};
			chip.addMouseListener(gesture);
			chip.addMouseMotionListener(gesture);
			grid.add(chip);
		}
		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.setAlignmentX(LEFT_ALIGNMENT);
		row.setPreferredSize(new Dimension(280, 30));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		row.add(strip);
		strip.setViewPosition(new Point(chipOffset, 0));
		SwingUtilities.invokeLater(() -> {
			if (row.getParent() != listBox || strip.getWidth() == 0) return;
			move.accept(chipOffset);
			if (group != null && names.contains(group)) {
				Rectangle bounds = grid.getComponent(names.indexOf(group)).getBounds();
				if (bounds.x < chipOffset) move.accept(bounds.x);
				else if (bounds.getMaxX() > chipOffset + strip.getWidth())
					move.accept(bounds.x + bounds.width - strip.getWidth());
			}
		});
		return row;
	}

	// 지금 정렬 이름 + ⌄ : 누르면 정렬 메뉴가 열린다
	private JPanel sortButton() {
		RoundPanel b = new RoundPanel(Color.WHITE, 10, false);
		b.setLayout(new BoxLayout(b, BoxLayout.X_AXIS));
		b.pressableBy(b);
		String prefix = !RestaurantList.byRate(sortMode) ? "" : RestaurantList.guest(sortMode) ? "손님 · " : state.isRealData() ? "네이버 · " : "외부 · ";
		b.add(Style.text(prefix + RestaurantList.SORTS[sortMode], 12, false, Style.SUB));
		b.add(Box.createHorizontalStrut(2));
		Chevron arrow = new Chevron(Chevron.Dir.DOWN, Style.SUB);
		b.add(arrow);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { showSortMenu(b, arrow); }
		});
		return b;
	}

	private void showSortMenu(JComponent anchor, Chevron arrow) {
		JPopupMenu menu = new JPopupMenu();
		menu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
			public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) { arrow.setDir(Chevron.Dir.UP); }
			public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) { arrow.setDir(Chevron.Dir.DOWN); }
			public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) { arrow.setDir(Chevron.Dir.DOWN); }
		});
		menu.setBackground(Color.WHITE);
		menu.setBorder(new javax.swing.border.LineBorder(new Color(225, 228, 232), 1, true));
		for (int i = 0; i < RestaurantList.SORTS.length; i++) {
			if (i == 1 || i == RestaurantList.FIRST_GUEST) {
				menu.addSeparator();
				JLabel basis = Style.text(RestaurantList.guest(i) ? "정령들의 후기 기준" : state.isRealData() ? "네이버 후기 기준" : "외부 분석 기준", 11, false, Style.SUB);
				basis.setBorder(new EmptyBorder(5, 14, 1, 12));
				menu.add(basis);
			}
			final int mode = i;
			JMenuItem item = new JMenuItem(RestaurantList.SORTS[i]);
			item.setFont(Style.font(14, i == sortMode));
			item.setForeground(i == sortMode ? Style.BRAND.darker() : Style.INK);
			item.setBackground(Color.WHITE);
			item.setBorder(new EmptyBorder(6, 0, 6, 18));
			item.addActionListener(e -> {
				sortMode = mode;
				showList(current);
			});
			menu.add(item);
		}
		Dimension d = menu.getPreferredSize();
		Point pos = SwingUtilities.convertPoint(anchor, 0, 0, this);
		int x = Math.max(6, pos.x + anchor.getWidth() - d.width);
		int y = pos.y + anchor.getHeight() + 4;
		if (y + d.height > getHeight() - 6) y = Math.max(6, pos.y - d.height - 4);
		menu.show(anchor, x - pos.x, y - pos.y);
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

	private static final java.util.Map<String, Image> PHOTOS = new java.util.HashMap<>();

	// 업종 기본 사진 (가게 사진이 없을 때). 네이버 업종처럼 세분된 이름도 낱말로 골라 맞춘다
	private Image categoryImage(String category) {
		String c = category;
		String f;
		if (c.contains("치킨") || c.contains("닭강정")) f = "food_chicken.jpg";
		else if (c.contains("중식") || c.contains("마라") || c.contains("양꼬치") || c.contains("짜장")) f = "food_jjajang.jpg";
		else if (c.contains("일식") || c.contains("초밥") || c.contains("회") || c.contains("돈가스") || c.contains("라면") || c.contains("우동")) f = "food_sushi.jpg";
		else if (c.contains("햄버거") || c.contains("버거")) f = "food_burger.jpg";
		else if (c.contains("피자") || c.contains("양식") || c.contains("이탈리아") || c.contains("멕시코")) f = "food_western.jpg";
		else if (c.contains("김밥")) f = "food_gimbap.jpg";
		else if (c.contains("떡볶이") || c.contains("분식")) f = "food_snack.jpg";
		else if (c.contains("카페")) f = "food_cafe.jpg";
		else if (c.contains("비빔밥")) f = "food_bibimbap.jpg";
		else f = "food_korean.jpg";
		return photo(f);
	}

	private Image photo(String f) {
		return PHOTOS.computeIfAbsent(f, file -> loadIcon(file));
	}

	private static void addCount(JPanel row, String source, int bad, int total) {
		row.add(Style.text(source + " ", 11, false, Style.SUB));
		if (total == 0) {
			row.add(Style.text("없음", 11, false, Style.SUB));
			return;
		}
		row.add(Style.text(String.valueOf(bad), 11, bad > 0, bad > 0 ? new Color(184,73,10) : Style.SUB));
		row.add(Style.text("/" + total, 11, false, Style.SUB));
	}

	private static final Icon LIT = new Icon() {
		public int getIconWidth() { return 19; }
		public int getIconHeight() { return 19; }
		public void paintIcon(Component c, Graphics graphics, int x, int y) {
			Graphics2D g = (Graphics2D)graphics.create();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			SpiritImages.draw(g, SpiritStage.CANDLE, x, y, 19, 1.2);
			g.dispose();
		}
	};

	// 대표 음식 그림과 가게 정보를 한 줄에 배치한다.
	private JPanel restaurantCard(Restaurant r, ShopVoices voices) {
		RoundPanel c = new RoundPanel(Color.WHITE, 0, false);
		c.setLayout(new BorderLayout(10, 0));
		c.setBorder(new EmptyBorder(8, 0, 8, 0));
		c.pressableBy(c);

		int size = 52;
		DishIcon dish = DishIcon.forRestaurant(r);
		Icon illustration = dish == null ? null : dish.icon(size);
		if (illustration != null) {
			c.add(new JLabel(illustration), BorderLayout.WEST);
		} else {
			Color[] tc = tileColors(r.getCategory());
			Image img = r.getPhoto() != null ? photo(r.getPhoto()) : categoryImage(r.getCategory());
			if (img != null)
				c.add(new ImageTile(img, tc[0], size), BorderLayout.WEST);
			else
				c.add(new LetterTile(r.getCategory().substring(0, 1), tc[0], tc[1], Style.font(16, true), size), BorderLayout.WEST);
		}

		JPanel body = new JPanel();
		body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
		body.setOpaque(false);
		ProgressService p = state.progress();
		JLabel name = Style.text(r.getName(), 15, true, Style.INK);
		if (p.isLit(r.getId())) {
			name.setIcon(LIT);
			name.setHorizontalTextPosition(SwingConstants.LEFT);
			name.getAccessibleContext().setAccessibleName(r.getName()+" · 내 지도에 불 켜짐");
		}
		body.add(name);
		body.add(Box.createVerticalStrut(3));
		String meta = r.getCategoryLabel() + " · " + r.getDistance() + "m";
		if (!p.isLit(r.getId()) && p.deliveryCount(r.getId()) > 0)
			meta += " · 배달 " + p.deliveryCount(r.getId()) + "/" + ProgressService.DELIVERY_TO_LIGHT;
		body.add(Style.text(meta, 12, false, Style.SUB));
		body.add(Box.createVerticalStrut(2));
		JPanel counts = Style.row();
		counts.add(Style.text("아쉬운 점  ", 11, true, Style.INK));
		if (state.isRealData() && r.getAnalyzed() == 0) {
			counts.add(Style.text(state.hasNoNaverText(r) ? "네이버 글 후기 없음" : "네이버 분석 자료 없음", 11, false, Style.SUB));
		} else {
			addCount(counts, state.isRealData() ? "네이버 후기" : "외부 후기", r.getMentionedCount(), r.getAnalyzed());
		}
		counts.add(Style.text(" · ", 11, false, Style.SUB));
		addCount(counts, "정령들의 후기", voices.getBad(), voices.getValid());
		if (counts.getPreferredSize().width > 238) {
			for (Component label : counts.getComponents())
				label.setFont(label.getFont().deriveFont(10f));
		}
		body.add(counts);
		c.add(body, BorderLayout.CENTER);

		c.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.openDetail(r); }
		});
		return c;
	}

	static RoundPanel mapShortcut(AppFrame app, JLabel mapLine) {
		RoundPanel mapRow = new RoundPanel(new Color(255, 248, 240), 40, false);
		mapRow.setLayout(new BorderLayout(8, 0));
		mapRow.setBorder(new EmptyBorder(4, 6, 4, 12));
		mapRow.add(new FoldedMapIcon(), BorderLayout.WEST);
		mapRow.add(mapLine, BorderLayout.CENTER);
		mapRow.add(new Chevron(Chevron.Dir.RIGHT, Style.INK), BorderLayout.EAST);
		mapRow.pressableBy(mapRow);
		mapRow.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.openMap(null); }
		});
		return mapRow;
	}

	// 홈과 내 정령 화면이 함께 쓰는 접힌 지도 아이콘
	private static class FoldedMapIcon extends JComponent {
		private static final Image IMAGE = loadMapIcon();

		private static Image loadMapIcon() {
			try {
				Image image = javax.imageio.ImageIO.read(AppPath.file("icons/spirit-map-folded.png"));
				if (image != null) return new ImageIcon(image.getScaledInstance(48, 48, Image.SCALE_AREA_AVERAGING)).getImage();
			} catch (java.io.IOException ignored) {}
			return null;
		}

		FoldedMapIcon() { setPreferredSize(new Dimension(24, 24)); }

		@Override protected void paintComponent(Graphics g) {
			if (IMAGE != null) g.drawImage(IMAGE, 0, (getHeight()-24)/2, 24, 24, this);
		}
	}

	private void search() {
		showList(list.search(searchField.getText().trim()));
	}
}
