import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 상세 화면: 식당 하나의 외부 리뷰 분석과 정령들의 후기를 따로 보여 주고,
// 아래 고정 버튼으로 '다녀왔어요' / '배달로 먹었어요' 리뷰를 남긴다
public class DetailScreen extends JPanel {
	private final AppFrame app;
	private final AppState state;
	private final JPanel detailBox = new ScrollPanel();
	private final JLabel detailTitle = new JLabel(" ", SwingConstants.CENTER);
	private final JButton visitBtn = bottomButton(UseMode.VISIT.getButton());
	private final JButton deliveryBtn = bottomButton(UseMode.DELIVERY.getButton());
	private final JLabel bottomNote = Style.text(" ", 11, false, Style.SUB);
	private Restaurant current;
	private final JPanel bottom = new JPanel();
	private final JPanel completed = new JPanel(new BorderLayout());
	private final JLabel done = Style.text("", 13, true, Style.INK);
	private java.time.LocalDate renderedDay;

	DetailScreen(AppFrame app, AppState state) {
		this.app = app;
		this.state = state;
		setLayout(new BorderLayout());
		setBackground(Color.WHITE);

		JPanel bar = new JPanel(new BorderLayout());
		bar.setBackground(Color.WHITE);
		bar.setBorder(new EmptyBorder(6, 20, 8, 20));
		JButton back = Style.circleButton("back");
		back.setToolTipText("뒤로");
		back.addActionListener(e -> app.goBack());
		JButton map = Style.circleButton("map");
		map.setToolTipText("정령의 지도에서 보기");
		map.addActionListener(e -> app.openMap(current));
		detailTitle.setFont(Style.font(17, true));
		detailTitle.setForeground(Style.INK);
		bar.add(back, BorderLayout.WEST);
		bar.add(detailTitle, BorderLayout.CENTER);
		bar.add(map, BorderLayout.EAST);
		add(bar, BorderLayout.NORTH);

		detailBox.setLayout(new BoxLayout(detailBox, BoxLayout.Y_AXIS));
		detailBox.setBackground(Color.WHITE);
		detailBox.setBorder(new EmptyBorder(4, 20, 20, 20));
		JScrollPane scroller = Style.scroll(detailBox);
		scroller.getViewport().setBackground(Color.WHITE);
		add(scroller, BorderLayout.CENTER);

		// 아래 고정 버튼 두 개 + 한 줄 안내
		bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
		bottom.setBackground(Color.WHITE);
		bottom.setBorder(new EmptyBorder(8, 16, 8, 16));
		JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
		buttons.setOpaque(false);
		buttons.setAlignmentX(LEFT_ALIGNMENT);
		buttons.add(visitBtn);
		buttons.add(deliveryBtn);
		visitBtn.addActionListener(e -> app.openExperience(current, UseMode.VISIT));
		deliveryBtn.addActionListener(e -> app.openExperience(current, UseMode.DELIVERY));
		bottom.add(buttons);
		bottom.add(Box.createVerticalStrut(5));
		bottomNote.setAlignmentX(LEFT_ALIGNMENT);
		bottom.add(bottomNote);
		JPanel bottomWrap = new JPanel(new BorderLayout());
		bottomWrap.setBackground(Color.WHITE);
		bottomWrap.add(Style.divider(), BorderLayout.NORTH);
		bottomWrap.add(bottom, BorderLayout.CENTER);
		completed.setBackground(Color.WHITE);
		completed.setBorder(new EmptyBorder(7, 18, 7, 16));
		completed.add(done);
		JButton replay = new MotionButton("다시 보기");
		replay.setFont(Style.font(12, true));
		replay.setForeground(Style.BRAND.darker());
		replay.setContentAreaFilled(false);
		replay.setBorder(new EmptyBorder(9, 8, 9, 4));
		replay.setIcon(new Icon() {
			public int getIconWidth() { return 18; }
			public int getIconHeight() { return 18; }
			public void paintIcon(Component c, Graphics g, int x, int y) {
				Graphics2D pen = (Graphics2D)g.create();
				pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				pen.setColor(c.getForeground());
				pen.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				pen.drawArc(x+3,y+3,12,12,150,300);
				pen.drawLine(x+9,y+3,x+12,y+1);
				pen.drawLine(x+9,y+3,x+12,y+6);
				pen.dispose();
			}
		});
		replay.addActionListener(e -> {
			if (state.progress().isLit(current.getId())) app.previewEffect(state.progress().getStage());
			else app.showGain(Math.max(0, state.progress().getXp()-ProgressService.XP_PER_REVIEW));
		});
		completed.add(replay, BorderLayout.EAST);
		bottomWrap.add(completed, BorderLayout.SOUTH);
		add(bottomWrap, BorderLayout.SOUTH);
		Timer dayCheck = new Timer(15000, e -> refreshDay());
		addHierarchyListener(e -> {
			if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) == 0) return;
			if (isShowing()) { refreshDay(); dayCheck.start(); }
			else dayCheck.stop();
		});

		state.addListener(() -> { if (current != null) render(false); });
	}

	private void refreshDay() {
		if (current != null && !state.today().equals(renderedDay)) render(false);
	}

	void showRestaurant(Restaurant r) {
		current = r;
		detailTitle.setText(r.getName());
		render(true);
	}

	Restaurant getCurrent() { return current; }

	private void render(boolean toTop) {
		Restaurant r = current;
		ProgressService p = state.progress();
		detailBox.removeAll();

		JPanel heading = Style.row();
		heading.add(Style.text(state.isRealData() ? "네이버 후기 분석" : "외부 후기 분석", 17, true, Style.INK));
		JButton analysisInfo = new MotionButton() {
			@Override protected void paintComponent(Graphics graphics) {
				Graphics2D g = (Graphics2D)graphics.create();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.translate(getWidth()/2, getHeight()/2);
				g.setColor(getModel().isRollover() ? Style.BRAND : Style.SUB);
				g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.drawOval(-7,-7,14,14);
				g.fillOval(-1,-4,2,2);
				g.drawLine(0,0,0,3);
				g.dispose();
			}
		};
		analysisInfo.setPreferredSize(new Dimension(26,24));
		analysisInfo.setMaximumSize(analysisInfo.getPreferredSize());
		analysisInfo.setBorder(null);
		analysisInfo.setContentAreaFilled(false);
		analysisInfo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		analysisInfo.getAccessibleContext().setAccessibleName("후기 분석 기준 보기");
		heading.add(analysisInfo);
		detailBox.add(heading);
		JPanel guide = new JPanel(new BorderLayout());
		guide.setAlignmentX(LEFT_ALIGNMENT);
		guide.setOpaque(false);
		guide.setBorder(new EmptyBorder(6,8,2,8));
		guide.add(Style.wrap(state.isRealData()
				? "가게마다 네이버 방문자 리뷰를 최신순으로 최대 " + ReviewFile.MAX_ANALYZED + "건까지 살펴보고 본문이 있는 후기만 분석해요. 키워드·별점만 남긴 후기는 제외해요. 자동 분류 결과는 실제 내용과 다를 수 있어요."
				: "방문·배달 리뷰를 합쳐 최신 " + ReviewFile.MAX_ANALYZED + "건까지 분석한 시연용 가상 자료예요.", 12, false, Style.SUB));
		guide.setVisible(false);
		detailBox.add(guide);
		analysisInfo.addActionListener(e -> {
			guide.setVisible(!guide.isVisible());
			analysisInfo.getAccessibleContext().setAccessibleName(guide.isVisible() ? "후기 분석 기준 닫기" : "후기 분석 기준 보기");
			detailBox.revalidate();
			detailBox.repaint();
			DragScroll.revealOpened(heading, guide, guide.isVisible());
		});
		detailBox.add(Box.createVerticalStrut(8));
		RoundPanel summary = new RoundPanel(Style.BG, 16, false);
		summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
		summary.setBorder(new EmptyBorder(12, 16, 14, 16));
		if (r.getAnalyzed() == 0) {
			String empty = state.hasNoNaverText(r) ? "네이버 글 후기 없음" : "아직 분석할 리뷰가 없어요";
			summary.add(Style.text(empty, 15, true, Style.INK));
		} else {
			summary.add(Style.text("아쉬운 점 언급 비율", 14, true, Style.INK));
			summary.add(Box.createVerticalStrut(2));
			JPanel row = Style.row();
			row.add(Style.text(String.format("%.1f%%", r.getMentionRate()), 26, true, Style.BRAND));
			row.add(Box.createHorizontalStrut(10));
			row.add(Style.text(r.getAnalyzed() + "건 중 " + r.getMentionedCount() + "건", 13, false, Style.SUB));
			summary.add(row);
		}
		detailBox.add(summary);

		Map<String, Integer> counts = r.itemCounts();
		if (!counts.isEmpty()) detailBox.add(Box.createVerticalStrut(6));
		ReviewTopics.addTo(detailBox, counts, (item, count) -> itemCard(r, item, count));

		// 2. 특이점
		if (r.getSpecials().length > 0) {
			detailBox.add(Box.createVerticalStrut(8));
			RoundPanel sp = new RoundPanel(Color.WHITE, 0, false);
			sp.setLayout(new BorderLayout(12, 0));
			sp.setBorder(new EmptyBorder(10, 0, 4, 0));
			sp.add(new IconTile("특이점", Style.BG, new Color(190, 130, 0), 40), BorderLayout.WEST);
			JPanel b = new JPanel();
			b.setLayout(new BoxLayout(b, BoxLayout.Y_AXIS));
			b.setOpaque(false);
			b.add(Style.text("특이점", 14, true, Style.INK));
			for (String s : r.getSpecials()) b.add(Style.wrap(s, 13, false, Style.SUB));
			sp.add(b, BorderLayout.CENTER);
			detailBox.add(sp);
		}

		// 3. 정령들의 후기 (외부 숫자와 섞지 않는다)
		detailBox.add(Box.createVerticalStrut(16));
		detailBox.add(Style.sectionBand(20));
		detailBox.add(Box.createVerticalStrut(16));
		detailBox.add(voicesSection(r));
		detailBox.add(Box.createVerticalStrut(16));
		detailBox.add(Style.sectionBand(20));
		detailBox.add(Box.createVerticalStrut(16));
		detailBox.add(Style.text("가게 정보", 16, true, Style.INK));
		detailBox.add(Box.createVerticalStrut(8));
		JPanel info = Style.row();
		info.add(Style.text(r.getCategoryLabel() + " · 정문에서 " + r.getDistance() + "m", 13, false, Style.SUB));
		detailBox.add(info);
		if (r.getAddress() != null) {
			detailBox.add(Box.createVerticalStrut(2));
			detailBox.add(Style.wrap(r.getAddress(), 13, false, Style.SUB));
		}
		if (r.getLink() != null) {
			// 네이버 지도에서 실제 가게 정보를 연다
			JLabel naver = Style.text("네이버 지도에서 보기 ›", 12, true, Style.INK);
			naver.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			naver.addMouseListener(new MouseAdapter() {
				@Override public void mouseClicked(MouseEvent e) {
					try {
						NaverMapLink.browse(r.getLink());
					} catch (Exception ex) {
						app.showToast("브라우저를 열지 못했어요");
					}
				}
			});
			detailBox.add(Box.createVerticalStrut(4));
			detailBox.add(naver);
		}

		detailBox.add(Box.createVerticalStrut(10));

		// 아래 버튼: 오늘 이미 남긴 가게면 막는다
		renderedDay = state.today();
		String block = p.blockReason(r.getId(), renderedDay);
		bottom.setVisible(block == null);
		completed.setVisible(block != null);
		done.setText("오늘 후기 작성 완료" + (p.isLit(r.getId()) ? " · 점등" : " · 배달 1/2"));
		visitBtn.setEnabled(block == null);
		deliveryBtn.setEnabled(block == null);
		String status = p.isLit(r.getId()) ? "내 지도에 불 켜짐"
				: p.deliveryCount(r.getId()) > 0 ? "배달 후기 1/2 · 한 번 더 남기면 점등" : "불 꺼짐 · 방문 후기 1건 또는 배달 후기 2건";
		bottomNote.setText(status);

		detailBox.revalidate();
		detailBox.repaint();
		if (toTop) SwingUtilities.invokeLater(() -> {
			detailBox.revalidate();
			((JViewport) detailBox.getParent()).setViewPosition(new Point(0, 0));
		});
	}

	// 외부 리뷰 항목 하나: 아이콘 | 이름·건수 | ⌄. 누르면 최신 리뷰 두 개와 '모두 보기'가 펼쳐진다
	private JPanel itemCard(Restaurant r, String item, int count) {
		RoundPanel c = new RoundPanel(Color.WHITE, 0, false);
		c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
		c.setBorder(new EmptyBorder(12, 0, 12, 0));

		JPanel head = new JPanel(new BorderLayout(12, 0)) {
			@Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
		};
		head.setOpaque(false);
		head.setAlignmentX(LEFT_ALIGNMENT);
		c.pressableBy(head);
		head.add(new IconTile(item, Style.BG, Style.BRAND, 42), BorderLayout.WEST);
		JPanel mid = new JPanel();
		mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
		mid.setOpaque(false);
		mid.add(Style.text(item, 15, true, Style.INK));
		mid.add(Style.text("분석한 " + r.getAnalyzed() + "건 중 " + item + " 언급 " + count + "건", 12, false, Style.SUB));
		head.add(mid, BorderLayout.CENTER);
		Chevron arrow = new Chevron(Chevron.Dir.DOWN, new Color(170, 176, 173));
		JPanel east = new JPanel(new BorderLayout(8, 0));
		east.setOpaque(false);
		east.add(Style.text(count + "건", 16, true, Style.INK), BorderLayout.CENTER);
		east.add(arrow, BorderLayout.EAST);
		head.add(east, BorderLayout.EAST);
		c.add(head);

		JPanel body = new JPanel();
		body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
		body.setOpaque(false);
		body.setAlignmentX(LEFT_ALIGNMENT);
		body.setBorder(new EmptyBorder(10, 0, 0, 0));
		ArrayList<Quote> quotes = r.quotesFor(item);
		RoundPanel qp = new RoundPanel(Style.BG, 14, false);
		qp.setLayout(new BoxLayout(qp, BoxLayout.Y_AXIS));
		qp.setBorder(new EmptyBorder(10, 12, 10, 12));
		for (int i = 0; i < Math.min(2, quotes.size()); i++) {
			if (i > 0) qp.add(Box.createVerticalStrut(10));
			qp.add(new ReviewItem(quotes.get(i)));
		}
		body.add(qp);
		JPanel all = Style.row();
		all.add(Style.text("리뷰 " + quotes.size() + "건 모두 보기", 13, true, Style.INK));
		all.add(Box.createHorizontalStrut(4));
		all.add(new Chevron(Chevron.Dir.RIGHT, Style.INK));
		all.setBorder(new EmptyBorder(10, 2, 2, 0));
		all.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		all.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.openReviews(r, item); }
		});
		body.add(all);
		// 최근 손님이 지금 상태를 알려 주는 세 버튼 (경험치 없음)
		body.add(new VotePanel(state, r.getId(), item, app));
		body.setVisible(false);
		c.add(body);

		head.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) {
				body.setVisible(!body.isVisible());
				DragScroll.revealOpened(head, body, body.isVisible());
				arrow.setDir(body.isVisible() ? Chevron.Dir.UP : Chevron.Dir.DOWN);
				c.revalidate();
				c.repaint();
			}
		});
		return c;
	}

	// 정령들의 후기 요약: '다 좋았어요 / 불편했어요' 두 갈래 비율과 막대 하나. 누르면 항목별 화면이 열린다
	private JPanel voicesSection(Restaurant r) {
		ShopVoices v = state.voicesOf(r.getId());
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setOpaque(false);
		box.setAlignmentX(LEFT_ALIGNMENT);
		JPanel head = new JPanel(new BorderLayout());
		head.setOpaque(false);
		head.setAlignmentX(LEFT_ALIGNMENT);
		head.add(Style.text("정령들의 후기", 17, true, Style.INK), BorderLayout.WEST);
		if (v.getValid() > 0) head.add(Style.text("응답 " + v.getValid() + "건", 13, false, Style.SUB), BorderLayout.EAST);
		head.setMaximumSize(new Dimension(Integer.MAX_VALUE, head.getPreferredSize().height));
		box.add(head);
		box.add(Box.createVerticalStrut(8));
		if (v.getValid() == 0 && v.getWithText().isEmpty()) {
			box.add(Style.wrap("아직 남긴 후기가 없어요.", 13, false, Style.SUB));
			return box;
		}
		RoundPanel card = new RoundPanel(Color.WHITE, 14, false);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(new EmptyBorder(4, 0, 4, 0));
		if (v.getValid() > 0) {
			VoicesScreen.addSummary(card,v);
			card.add(Box.createVerticalStrut(10));
		}
		if (!v.getItemCounts().isEmpty()) {
			card.add(Box.createVerticalStrut(6));
			card.add(Style.text("많이 언급된 아쉬운 점",16,true,Style.INK));
			card.add(Box.createVerticalStrut(4));
			int shown = 0;
			for (Map.Entry<String, Integer> entry : v.getItemCounts().entrySet()) {
				if (shown == 2) break;
				if (shown > 0) card.add(Style.divider());
				card.add(VoicesScreen.topicHeader(v,entry.getKey(),entry.getValue(),null));
				shown++;
			}
			card.add(Box.createVerticalStrut(8));
		}
		JPanel more = Style.row();
		more.add(Box.createHorizontalGlue());
		more.add(Style.text(v.getWithText().isEmpty() ? "상세 통계 보기" : "정령들의 이야기 " + v.getWithText().size() + "건 보기", 13, true, Style.INK));
		more.add(Box.createHorizontalStrut(4));
		more.add(new Chevron(Chevron.Dir.RIGHT, Style.INK));
		more.add(Box.createHorizontalGlue());
		card.add(more);
		card.pressableBy(card);
		card.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.openVoices(r); }
		});
		box.add(card);
		return box;
	}

	private static JButton bottomButton(String text) {
		JButton b = new MotionButton(text) {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				Color bg = !isEnabled() ? new Color(236, 238, 241) : Style.BRAND;
				if (getModel().isPressed()) bg = bg.darker();
				g2.setColor(bg);
				g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
				g2.setFont(getFont());
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(!isEnabled() ? new Color(160, 166, 172) : Color.WHITE);
				g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
				g2.dispose();
			}
		};
		b.setFont(Style.font(13, true));
		b.setPreferredSize(new Dimension(140, 38));
		b.setBorderPainted(false);
		b.setContentAreaFilled(false);
		b.setFocusPainted(false);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return b;
	}
}
