import java.awt.*;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 정령들의 후기 화면: 한 가게에 이 앱 손님들이 남긴 응답을 자세히 보여 준다.
// 위에는 '다 좋았어요 / 불편했어요' 요약, 아래에는 불편 항목마다 비율·건수·막대, 정도별 건수와 자유 후기 목록
class VoicesScreen extends JPanel {
	static final Color GOOD = new Color(52, 120, 220);   // 다 좋았어요
	static final Color BAD = Style.BRAND;                 // 불편했어요

	private final AppState state;
	private final JPanel box = new ScrollPanel();
	private final JLabel title = new JLabel(" ", SwingConstants.CENTER);
	private Restaurant current;
	private final java.util.Set<String> selected = new java.util.LinkedHashSet<>();
	private final JLabel storyCount = Style.text("",12,false,Style.SUB);
	private StoryFilters filters;
	private JPanel storyHeading, storyRows;
	private ShopVoices.Order order = ShopVoices.Order.LATEST;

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
		order = ShopVoices.Order.LATEST;
		selected.clear();
		current = r;
		title.setText("정령들의 후기");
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
			addStories(v);
			box.revalidate();
			box.repaint();
			return;
		}

		addSummary(box, v);
		if (!v.getItemCounts().isEmpty()) {
			box.add(Box.createVerticalStrut(20));
			box.add(Style.text("많이 언급된 아쉬운 점", 16, true, Style.INK));
			box.add(Box.createVerticalStrut(4));
			ReviewTopics.addTo(box, v.getItemCounts(), (item, count) -> itemRow(v, item, count));
		}
		addStories(v);
		box.revalidate();
		box.repaint();
	}

	static void addSummary(JPanel parent, ShopVoices v) {
		int good = percent(v.getGood(),v.getValid());
		JPanel pair = new JPanel(new GridLayout(1,2));
		pair.setOpaque(false);
		pair.setAlignmentX(LEFT_ALIGNMENT);
		pair.add(metric("다 좋았어요", good, v.getGood(), GOOD));
		pair.add(metric("아쉬웠어요", 100-good, v.getBad(), BAD));
		pair.setMaximumSize(new Dimension(Integer.MAX_VALUE,pair.getPreferredSize().height));
		parent.add(pair);
		parent.add(Box.createVerticalStrut(10));
		parent.add(new SplitBar(v.getGood(),v.getBad()));
	}

	private static JPanel metric(String label, int pct, int count, Color color) {
		JPanel column = new JPanel();
		column.setLayout(new BoxLayout(column,BoxLayout.Y_AXIS));
		column.setOpaque(false);
		JLabel value = Style.text(pct+"%",26,true,color);
		JLabel caption = Style.text(label+" · "+count+"건",13,true,Style.INK);
		value.setAlignmentX(CENTER_ALIGNMENT);
		caption.setAlignmentX(CENTER_ALIGNMENT);
		column.add(value);
		column.add(caption);
		return column;
	}

	static RoundPanel topicHeader(ShopVoices v, String item, int n, Chevron arrow) {
		// 가게 상세의 미리보기는 카드 전체가 한 버튼이므로 행이 호버 배경을 덮지 않게 한다.
		Color fill = arrow == null ? new Color(0, 0, 0, 0) : Color.WHITE;
		RoundPanel top = new RoundPanel(fill,12,false);
		top.setLayout(new BorderLayout(8,0));
		top.setBorder(new EmptyBorder(6,0,6,0));
		top.add(new IconTile(item,Style.BG,BAD,30),BorderLayout.WEST);
		UseMode mode = UseMode.onlyFor(item);
		int base = v.validFor(item);
		JPanel name = Style.row();
		name.add(Style.text(item,14,true,Style.INK));
		name.add(Box.createHorizontalStrut(7));
		name.add(Style.text((mode == null ? "전체" : mode.getLabel())+" "+base+"건 기준",11,false,Style.SUB));
		top.add(name,BorderLayout.CENTER);
		JPanel end = Style.row();
		end.add(Style.text(percent(n,base)+"%",16,true,Style.INK));
		end.add(Style.text(" · "+n+"건  ",12,false,Style.SUB));
		if (arrow != null) end.add(arrow);
		top.add(end,BorderLayout.EAST);
		return top;
	}

	private static String detailTitle(String item) {
		switch (item) {
			case "웨이팅": return "대기 시간";
			case "배달 지연": return "예정보다 늦은 시간";
			default: return "세부 응답";
		}
	}

	private JPanel itemRow(ShopVoices v, String item, int n) {
		RoundPanel row = new RoundPanel(Color.WHITE,12,false);
		row.setLayout(new BoxLayout(row,BoxLayout.Y_AXIS));
		Chevron arrow = new Chevron(Chevron.Dir.DOWN,Style.SUB);
		RoundPanel top = topicHeader(v,item,n,arrow);
		row.add(top);

		JPanel detail = new JPanel();
		detail.setOpaque(false);
		detail.setAlignmentX(LEFT_ALIGNMENT);
		detail.setLayout(new BoxLayout(detail,BoxLayout.Y_AXIS));
		detail.setBorder(new EmptyBorder(2,38,8,0));
		JPanel line = Style.row();
		String label = detailTitle(item);
		line.add(Style.text(label,12,true,Style.INK));
		line.add(Box.createHorizontalGlue());
		int written = v.storyCounts().getOrDefault(item,0);
		if (written > 0) {
			MotionButton link = smallButton("관련 글 "+written+"건 보기 ›");
			link.addActionListener(e -> {
				filters.selectOnly(item);
				DragScroll.revealOpened(storyHeading,storyRows,true);
			});
			line.add(link);
		}
		detail.add(line);
		detail.add(Box.createVerticalStrut(6));
		detail.add(distribution(v,item));
		detail.setVisible(false);
		row.add(detail);
		top.pressableBy(top);
		top.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				boolean open = !detail.isVisible();
				detail.setVisible(open);
				arrow.setDir(open ? Chevron.Dir.UP : Chevron.Dir.DOWN);
				row.revalidate();
				row.repaint();
				DragScroll.revealOpened(top,detail,open);
			}
		});
		return row;
	}

	private static String levelLabel(String level) {
		switch (level) {
			case "10분 이내": return "10분 이내 (이전)";
			case "10~20분 늦었어요": return "10~20분 (이전)";
			default: return level.replace(" 늦었어요","");
		}
	}

	// 각 막대의 분모는 이 항목을 선택한 후기 수다. 글을 쓰지 않은 응답도 포함한다.
	static JPanel distribution(ShopVoices voices, String item) {
		int mentions = voices.getItemCounts().getOrDefault(item,0);
		JPanel chart = new JPanel(new BorderLayout(10,0));
		chart.setOpaque(false);
		chart.setAlignmentX(LEFT_ALIGNMENT);
		JPanel labels = new JPanel(new GridLayout(0,1,0,8));
		JPanel bars = new JPanel(new GridLayout(0,1,0,8));
		JPanel counts = new JPanel(new GridLayout(0,1,0,8));
		labels.setOpaque(false);
		bars.setOpaque(false);
		counts.setOpaque(false);
		Map<String, Integer> levels = voices.levelsOf(item);
		for (String level : levels.keySet()) {
			int count = levels.get(level);
			String label = levelLabel(level);
			Color ink = count == 0 ? Style.SUB : Style.INK;
			labels.add(Style.text(label,12,false,ink));
			bars.add(new LevelBar(count,mentions));
			JLabel value = Style.text(count+"건",12,count>0,ink);
			value.setHorizontalAlignment(SwingConstants.RIGHT);
			counts.add(value);
		}
		chart.add(labels,BorderLayout.WEST);
		chart.add(bars,BorderLayout.CENTER);
		chart.add(counts,BorderLayout.EAST);
		return chart;
	}

	private static class LevelBar extends JComponent {
		private final int count, total;

		LevelBar(int count, int total) {
			this.count = count;
			this.total = total;
			setPreferredSize(new Dimension(64,6));
		}

		@Override protected void paintComponent(Graphics graphics) {
			Graphics2D g = (Graphics2D)graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
			int y = (getHeight()-6)/2;
			g.setColor(new Color(238,240,243));
			g.fillRoundRect(0,y,getWidth(),6,6,6);
			if (count > 0 && total > 0) {
				g.setColor(BAD);
				int width = Math.max(1,Math.round((float)count*getWidth()/total));
				g.fillRoundRect(0,y,width,6,6,6);
			}
			g.dispose();
		}
	}

	private static MotionButton smallButton(String text) {
		MotionButton b = new MotionButton(text);
		b.setContentAreaFilled(false);
		b.setFont(Style.font(12,true));
		b.setForeground(Style.SUB);
		b.setBorder(new EmptyBorder(3,0,3,0));
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return b;
	}

	private void addStories(ShopVoices voices) {
		box.add(Box.createVerticalStrut(14));
		box.add(Style.sectionBand(20));
		box.add(Box.createVerticalStrut(14));
		JPanel heading = Style.row();
		heading.add(Style.text("정령들의 이야기", 16, true, Style.INK));
		storyHeading = heading;
		heading.add(storyCount);
		heading.add(Box.createHorizontalGlue());
		box.add(heading);
		JPanel rows = new JPanel();
		rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
		rows.setAlignmentX(LEFT_ALIGNMENT);
		rows.setOpaque(false);
		if (voices.getWithText().size() > 1) {
			MotionButton sort = new MotionButton(order.label);
			sort.setBorder(new EmptyBorder(4, 4, 4, 4));
			sort.setContentAreaFilled(false);
			sort.setFont(Style.font(12,false));
			sort.setForeground(Style.SUB);
			sort.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			sort.addActionListener(e -> showOrder(sort, rows, voices));
			heading.add(sort);
			Chevron arrow = new Chevron(Chevron.Dir.DOWN,Style.SUB);
			arrow.setCursor(sort.getCursor());
			arrow.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override public void mouseClicked(java.awt.event.MouseEvent e) { sort.doClick(0); }
			});
			heading.add(arrow);
		}
		storyRows = rows;
		filters = new StoryFilters(voices, selected, () -> fillStories(rows,voices));
		box.add(Box.createVerticalStrut(6));
		box.add(filters);
		box.add(Box.createVerticalStrut(3));
		box.add(rows);
		fillStories(rows, voices);
	}

	private void showOrder(JButton button, JPanel rows, ShopVoices voices) {
		JPopupMenu menu = new JPopupMenu();
		menu.setBackground(Color.WHITE);
		menu.setBorder(BorderFactory.createLineBorder(new Color(225,228,232)));
		for (ShopVoices.Order option : ShopVoices.Order.values()) {
			JMenuItem item = new JMenuItem(option.label);
			item.setFont(Style.font(13,option == order));
			item.setForeground(option == order ? Style.BRAND.darker() : Style.INK);
			item.setBackground(Color.WHITE);
			item.setBorder(new EmptyBorder(8,4,8,16));
			item.addActionListener(e -> {
				if (option == order) return;
				order = option;
				button.setText(order.label);
				fillStories(rows, voices);
				box.revalidate();
				box.repaint();
			});
			menu.add(item);
		}
		Dimension size = menu.getPreferredSize();
		Point pos = SwingUtilities.convertPoint(button,0,0,this);
		int y = pos.y + button.getHeight();
		if (y + size.height > getHeight()) y = pos.y - size.height;
		menu.show(this, getWidth()-20-size.width, Math.max(0,y));
	}

	private void fillStories(JPanel rows, ShopVoices voices) {
		rows.removeAll();
		boolean first = true;
		List<Experience> stories = voices.stories(order, selected, filters.mode());
		storyCount.setText("  " + stories.size() + "건");
		if (stories.isEmpty()) {
			rows.add(Box.createVerticalStrut(10));
			rows.add(Style.text(selected.isEmpty() && filters.mode()==null ? "아직 남긴 글이 없어요." : "조건에 맞는 글이 없어요.",13,false,Style.SUB));
		}
		for (Experience e : stories) {
			if (!first) rows.add(Style.divider());
			first = false;
			rows.add(Box.createVerticalStrut(8));
			boolean mine = state.getMine().contains(e);
			// 시연용 글에는 작성자 정보가 없어 제출 ID로 일관된 그림을 고른다.
			SpiritStage[] stages = SpiritStage.values();
			SpiritStage stage = mine ? state.progress().getStage()
					: stages[Math.floorMod(e.getId().hashCode(), stages.length)];
			JPanel meta = Style.row();
			meta.add(new SpiritAvatar(state, 24, stage));
			meta.add(Box.createHorizontalStrut(6));
			meta.add(Style.text(mine ? "내 후기" : stage.getTitle()+" 정령", 13, true, Style.INK));
			meta.add(Style.text(" · "+e.getMode().getLabel(), 12, false, Style.SUB));
			meta.add(Box.createHorizontalGlue());
			meta.add(Style.text(e.getDate().toString().replace('-', '.'), 11, false, Style.SUB));
			rows.add(meta);
			rows.add(Box.createVerticalStrut(3));
			HighlightText body = new HighlightText(e.getText(), null, Style.font(14,false), Style.INK);
			MotionButton more = smallButton("더보기");
			more.setAlignmentX(LEFT_ALIGNMENT);
			more.setVisible(false);
			body.setMaxLines(3);
			body.setOnCutChange(() -> more.setVisible(body.isLong()));
			more.addActionListener(event -> {
				boolean open = body.getMaxLines()>0;
				body.setMaxLines(open ? 0 : 3);
				more.setText(open ? "접기" : "더보기");
				rows.revalidate();
				rows.repaint();
			});
			rows.add(body);
			rows.add(more);
			rows.add(Box.createVerticalStrut(2));
			String tags = (e.isGood() || e.isForgot() ? "" : "아쉬운 점  ") + String.join(" · ",e.getAnswers());
			rows.add(Style.wrap(tags,12,false,e.isGood() ? GOOD : Style.SUB));
			rows.add(Box.createVerticalStrut(8));
		}
		rows.revalidate();
		box.revalidate();
		box.repaint();
	}

	static int percent(int n, int total) {
		return total == 0 ? 0 : (int) Math.round(n * 100.0 / total);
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
			setPreferredSize(new Dimension(160, 6));
			setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
			setAlignmentX(LEFT_ALIGNMENT);
		}

		@Override protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int w = getWidth(), h = getHeight();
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
