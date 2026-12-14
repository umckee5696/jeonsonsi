import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 상세 화면: 식당 하나의 단점을 방문/배달로 나눠 보여 준다
public class DetailScreen extends JPanel {
	private AppFrame app;
	private RestaurantList list;         // 주변 평균을 계산할 식당 전체
	private JPanel detailBox = new ScrollPanel();
	private JLabel detailTitle = new JLabel(" ", SwingConstants.CENTER);
	private SegTabs seg;
	private SegButton visitBtn, deliveryBtn;
	private Restaurant current;          // 지금 보고 있는 식당
	private boolean showVisit = true;    // true면 방문, false면 배달

	DetailScreen(AppFrame app, RestaurantList list) {
		this.app = app;
		this.list = list;
		setLayout(new BorderLayout());
		setBackground(Color.WHITE);

		JPanel head = new JPanel();
		head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
		head.setBackground(Color.WHITE);
		head.setBorder(new EmptyBorder(6, 20, 8, 20));

		JPanel bar = new JPanel(new BorderLayout());
		bar.setOpaque(false);
		bar.setAlignmentX(LEFT_ALIGNMENT);
		JButton back = Style.circleButton("back");
		back.setToolTipText("목록으로");
		back.addActionListener(e -> app.showScreen("list"));
		JButton map = Style.circleButton("map");
		map.setToolTipText("지도 보기");
		map.addActionListener(e -> JOptionPane.showMessageDialog(this,
				"시연 화면에서는 가상 식당이라 지도를 열지 않습니다.\n실제 앱에서는 네이버 지도에서 해당 식당을 엽니다."));
		detailTitle.setFont(Style.font(17, true));
		detailTitle.setForeground(Style.INK);
		bar.add(back, BorderLayout.WEST);
		bar.add(detailTitle, BorderLayout.CENTER);
		bar.add(map, BorderLayout.EAST);
		bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, bar.getPreferredSize().height));
		head.add(bar);
		head.add(Box.createVerticalStrut(10));

		// [방문 | 배달] 둥근 토글
		seg = new SegTabs();
		visitBtn = new SegButton("방문 리뷰", Style.font(14, true));
		deliveryBtn = new SegButton("배달 리뷰", Style.font(14, true));
		visitBtn.addActionListener(e -> { showVisit = true; seg.slideTo(0); render(); });
		deliveryBtn.addActionListener(e -> { showVisit = false; seg.slideTo(1); render(); });
		seg.add(visitBtn);
		seg.add(deliveryBtn);
		head.add(seg);
		add(head, BorderLayout.NORTH);

		detailBox.setLayout(new BoxLayout(detailBox, BoxLayout.Y_AXIS));
		detailBox.setBackground(Color.WHITE);
		detailBox.setBorder(new EmptyBorder(8, 20, 20, 20));
		JScrollPane scroller = Style.scroll(detailBox);
		scroller.getViewport().setBackground(Color.WHITE);
		add(scroller, BorderLayout.CENTER);
	}

	// 식당을 받아서 방문 탭부터 보여 준다
	void showRestaurant(Restaurant r) {
		current = r;
		showVisit = true;
		seg.jumpTo(0);
		detailTitle.setText(r.getName());
		render();
	}

	private void render() {
		visitBtn.setChosen(showVisit);
		deliveryBtn.setChosen(!showVisit);
		String kind = showVisit ? "방문" : "배달";
		TabData t = showVisit ? current.getVisit() : current.getDelivery();
		detailBox.removeAll();

		// 1. 요약: 카드 하나에 비율과 주변 평균 비교만. 바로 아래에 단점 목록이 나오게 한다
		int myRate = t.getRate();
		int nearRate = list.nearAverage(kind);
		Level overall = Level.compare(myRate, nearRate);
		String verdict = "주변 평균 " + nearRate + "%" + (overall == Level.SAME ? "와 비슷해요" : overall == Level.MORE ? "보다 높아요" : "보다 낮아요");
		RoundPanel summary = new RoundPanel(overall.getSoft(), 16, false);
		summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
		summary.setBorder(new EmptyBorder(12, 16, 14, 16));
		summary.add(Style.text("불편 리뷰 비율", 15, true, Style.INK));   // 숫자의 뜻을 숫자 바로 위에 쓴다
		summary.add(Box.createVerticalStrut(2));
		JPanel sumRow = new JPanel(new BorderLayout(14, 0));
		sumRow.setOpaque(false);
		sumRow.setAlignmentX(LEFT_ALIGNMENT);
		sumRow.add(Style.text(myRate + "%", 36, true, overall.getColor()), BorderLayout.WEST);
		JPanel sumText = new JPanel();
		sumText.setLayout(new BoxLayout(sumText, BoxLayout.Y_AXIS));
		sumText.setOpaque(false);
		sumText.add(Style.text(verdict, 15, true, overall.getColor()));
		sumText.add(Box.createVerticalStrut(3));
		sumText.add(Style.text(kind + " 리뷰 " + t.getAnalyzed() + "건 중 " + t.getMentioned() + "건", 12, false, new Color(78, 86, 95)));
		JPanel sumMid = new JPanel(new GridBagLayout());     // 글 두 줄을 숫자 높이의 가운데에 놓는다
		sumMid.setOpaque(false);
		GridBagConstraints gc = new GridBagConstraints();
		gc.weightx = 1;
		gc.fill = GridBagConstraints.HORIZONTAL;
		sumMid.add(sumText, gc);
		sumRow.add(sumMid, BorderLayout.CENTER);
		sumRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, sumRow.getPreferredSize().height));
		summary.add(sumRow);
		detailBox.add(summary);
		if (t.getAnalyzed() < 100) {
			detailBox.add(Box.createVerticalStrut(6));
			detailBox.add(Style.text("리뷰 수가 적어 일관된 불편한 점을 찾기 어려울 수 있어요", 12, false, Level.MORE.getColor()));
		}

		// 3. 단점 목록: 주의할 점 → 비슷한 점 → 오히려 나은 점으로 묶는다. 카드를 누르면 펼쳐진다
		int max = Math.max(10, t.getMaxRate()) * 5 / 4;   // 막대 눈금: 가장 큰 값보다 조금 여유 있게
		for (Level lv : Level.values()) {
			ArrayList<Weakness> group = t.byLevel(lv);
			if (group.isEmpty()) continue;
			detailBox.add(Box.createVerticalStrut(18));
			detailBox.add(Style.sectionBand(20));     // 묶음 사이를 굵은 띠로 끊는다
			detailBox.add(Box.createVerticalStrut(18));
			JPanel gt = Style.row();
			gt.add(Style.text(groupTitle(lv) + " ", 18, true, Style.INK));
			gt.add(Style.text(String.valueOf(group.size()), 18, true, lv.getColor()));
			detailBox.add(gt);
			detailBox.add(Box.createVerticalStrut(2));
			for (int i = 0; i < group.size(); i++) {
				if (i > 0) detailBox.add(Style.divider());
				detailBox.add(weaknessCard(group.get(i), max, t.getAnalyzed()));
			}
		}
		detailBox.add(Box.createVerticalStrut(6));
		detailBox.add(Style.sectionBand(20));
		detailBox.add(Box.createVerticalStrut(6));

		// 4. 특이점 (방문 탭에만)
		if (showVisit && current.getSpecials().length > 0) {
			RoundPanel sp = new RoundPanel(Color.WHITE, 0, false);
			sp.setLayout(new BorderLayout(12, 0));
			sp.setBorder(new EmptyBorder(14, 0, 14, 0));
			sp.add(new IconTile("특이점", Style.BG, new Color(190, 130, 0), 46), BorderLayout.WEST);
			JPanel b = new JPanel();
			b.setLayout(new BoxLayout(b, BoxLayout.Y_AXIS));
			b.setOpaque(false);
			b.add(Style.text("특이점", 15, true, Style.INK));
			for (String s : current.getSpecials())
				b.add(Style.wrap(s, 13, false, Style.SUB));
			sp.add(b, BorderLayout.CENTER);
			detailBox.add(sp);
			detailBox.add(Box.createVerticalStrut(10));
		}

		// 5. 사장님 안내: 카드 전체가 버튼인 한 줄 배너 (아이콘 | 글 | ›). 따로 버튼 줄을 두지 않아 빈 공간이 생기지 않는다
		RoundPanel owner = new RoundPanel(Style.BRAND_SOFT, 16, false);
		owner.setLayout(new BorderLayout(12, 0));
		owner.setBorder(new EmptyBorder(14, 14, 14, 12));
		owner.add(centered(new IconTile("가게", Color.WHITE, Style.BRAND, 44)), BorderLayout.WEST);
		JPanel ob = new JPanel();
		ob.setLayout(new BoxLayout(ob, BoxLayout.Y_AXIS));
		ob.setOpaque(false);
		ob.add(Box.createVerticalGlue());
		ob.add(Style.text("가게 사장님이세요?", 14, true, Style.INK));
		ob.add(Box.createVerticalStrut(2));
		ob.add(Style.wrap("인증하고 불편한 점마다 한마디를 남겨 보세요.<br>등록은 무료예요.", 12, false, Style.SUB));
		ob.add(Box.createVerticalGlue());
		owner.add(ob, BorderLayout.CENTER);
		owner.add(centered(new Chevron(Chevron.Dir.RIGHT, Style.BRAND)), BorderLayout.EAST);
		owner.pressableBy(owner);
		owner.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				JOptionPane.showMessageDialog(DetailScreen.this,
						"실제 앱에서는 사업자 등록 정보로 사장님 인증을 진행합니다.\n시연 화면에서는 인증 기능을 지원하지 않습니다.");
			}
		});
		detailBox.add(owner);
		detailBox.add(Box.createVerticalStrut(12));

		detailBox.add(Style.wrap("비방글이나 악의적인 리뷰가 포함될 가능성이 높은 1점 리뷰는 제외했어요.<br>%는 불편한 점을 언급한 리뷰 비율, 주변은 반경 1km 평균이에요.", 11, false, Style.SUB));
		detailBox.revalidate();
		detailBox.repaint();
		SwingUtilities.invokeLater(() -> {
			detailBox.revalidate();
			((JViewport) detailBox.getParent()).setViewPosition(new Point(0, 0));
		});
	}

	private String groupTitle(Level lv) {
		return lv == Level.MORE ? "주의할 점" : lv == Level.SAME ? "주변 식당과 비슷한 점" : "오히려 나은 점";
	}

	private JPanel weaknessCard(Weakness w, int max, int analyzed) {
		Level level = w.getLevel();
		RoundPanel c = new RoundPanel(Color.WHITE, 0, false);      // 박스 없이 항목 사이의 선으로만 나눈다
		c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
		c.setBorder(new EmptyBorder(14, 0, 14, 0));

		// 접힌 상태에서 보이는 줄: 아이콘 칸, 이름과 배지, 큰 퍼센트
		JPanel head = new JPanel(new BorderLayout(12, 0)) {
			// 요약 문장이 폭에 따라 줄 수가 바뀌므로 높이를 그때그때 계산한다
			@Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
		};
		head.setOpaque(false);
		head.setAlignmentX(LEFT_ALIGNMENT);
		c.pressableBy(head);
		head.add(new IconTile(w.getName(), Style.BG, level.getColor(), 46), BorderLayout.WEST);
		JPanel mid = new JPanel();
		mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
		mid.setOpaque(false);
		mid.add(Style.text(w.getName(), 16, true, Style.INK));
		mid.add(Box.createVerticalStrut(3));
		mid.add(Style.wrap(w.getHeadline(), 13, false, new Color(78, 86, 95)));
		head.add(mid, BorderLayout.CENTER);
		JPanel nums = new JPanel();
		nums.setLayout(new BoxLayout(nums, BoxLayout.Y_AXIS));
		nums.setOpaque(false);
		JLabel rate = Style.text(w.getRate() + "%", 18, true, level == Level.SAME ? Style.INK : level.getColor());
		rate.setAlignmentX(RIGHT_ALIGNMENT);
		JLabel avg = Style.text("주변 " + w.getAvg() + "%", 11, false, Style.SUB);
		avg.setAlignmentX(RIGHT_ALIGNMENT);
		nums.add(rate);
		nums.add(avg);
		// 퍼센트 옆 ⌄/⌃ : 그 자리에서 펼쳐지고 접힌다는 표시
		Chevron arrow = new Chevron(Chevron.Dir.DOWN, new Color(170, 176, 173));
		JPanel east = new JPanel(new BorderLayout(8, 0));
		east.setOpaque(false);
		east.add(nums, BorderLayout.CENTER);
		east.add(arrow, BorderLayout.EAST);
		head.add(east, BorderLayout.EAST);
		c.add(head);

		// 펼친 상태에서 보이는 내용
		JPanel body = new JPanel();
		body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
		body.setOpaque(false);
		body.setAlignmentX(LEFT_ALIGNMENT);
		body.setBorder(new EmptyBorder(12, 0, 0, 0));
		body.add(barRow("이 식당", w.getRate(), max, level.getColor(), true));
		body.add(barRow("주변", w.getAvg(), max, new Color(196, 202, 199), false));
		ArrayList<Quote> quotes = w.getQuotes();
		if (quotes.size() > 0) {
			RoundPanel qp = new RoundPanel(Style.BG, 14, false);
			qp.setLayout(new BoxLayout(qp, BoxLayout.Y_AXIS));
			qp.setBorder(new EmptyBorder(10, 12, 10, 12));
			for (int i = 0; i < Math.min(2, quotes.size()); i++) {
				if (i > 0) qp.add(Box.createVerticalStrut(10));
				qp.add(new ReviewItem(quotes.get(i)));
			}
			body.add(Box.createVerticalStrut(8));
			body.add(qp);
			JPanel all = Style.row();
			all.add(Style.text("리뷰 " + quotes.size() + "건 모두 보기", 13, true, Style.INK));
			all.add(Box.createHorizontalStrut(4));
			all.add(new Chevron(Chevron.Dir.RIGHT, Style.INK));
			all.setBorder(new EmptyBorder(10, 2, 2, 0));
			all.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			all.addMouseListener(new MouseAdapter() {
				@Override public void mouseClicked(MouseEvent e) { app.openReviews(current, showVisit ? "방문" : "배달", w); }
			});
			body.add(all);
		} else {
			// 언급한 리뷰가 없으면 없다고 알려 준다
			RoundPanel empty = new RoundPanel(Style.BG, 14, false);
			empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
			empty.setBorder(new EmptyBorder(10, 12, 10, 12));
			empty.add(Style.wrap("분석한 리뷰 " + analyzed + "건 중 '" + w.getName() + "' 불편을 언급한 리뷰가 없어요.", 13, false, Style.SUB));
			if (level == Level.LESS)
				empty.add(Style.wrap("주변 식당보다 좋은 점이에요!", 13, true, Level.LESS.getColor()));
			body.add(Box.createVerticalStrut(8));
			body.add(empty);
		}
		if (w.getComment() != null || level == Level.MORE) {
			RoundPanel owner = new RoundPanel(Style.BRAND_SOFT, 14, false);
			owner.setLayout(new BoxLayout(owner, BoxLayout.Y_AXIS));
			owner.setBorder(new EmptyBorder(10, 12, 10, 12));
			owner.add(Style.text("사장님 한마디", 11, true, Style.BRAND));
			if (w.getComment() != null)
				owner.add(Style.wrap(w.getComment(), 13, false, Style.INK));
			else
				owner.add(Style.text("아직 등록된 한마디가 없어요", 12, false, Style.SUB));
			body.add(Box.createVerticalStrut(8));
			body.add(owner);
		}
		// 최근 손님이 지금 상태를 알려 주는 세 버튼 (리뷰 불편 비율과는 따로 센다)
		body.add(new VotePanel(w.getVotes(), showVisit ? "방문자" : "주문자", app));
		// 처음엔 모두 접어서 요약 문장만 빠르게 훑게 한다. 누르면 펼쳐진다
		body.setVisible(false);
		c.add(body);

		head.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) {
				body.setVisible(!body.isVisible());
				arrow.setDir(body.isVisible() ? Chevron.Dir.UP : Chevron.Dir.DOWN);
				c.revalidate();
				c.repaint();
			}
		});
		return c;
	}

	private JPanel barRow(String who, int value, int max, Color color, boolean strong) {
		JPanel row = new JPanel(new BorderLayout(10, 0));
		row.setOpaque(false);
		row.setAlignmentX(LEFT_ALIGNMENT);
		JLabel name = Style.text(who, 12, strong, strong ? Style.INK : Style.SUB);
		name.setPreferredSize(new Dimension(44, 20));
		row.add(name, BorderLayout.WEST);
		row.add(new ThinBar(value, max, color), BorderLayout.CENTER);
		JLabel num = Style.text(value + "%", 12, strong, strong ? Style.INK : Style.SUB);
		num.setPreferredSize(new Dimension(34, 20));
		num.setHorizontalAlignment(SwingConstants.RIGHT);
		row.add(num, BorderLayout.EAST);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		return row;
	}

	// 부품을 위아래 가운데에 놓는 칸
	private static JPanel centered(JComponent c) {
		JPanel p = new JPanel(new GridBagLayout());
		p.setOpaque(false);
		p.add(c);
		return p;
	}
}
