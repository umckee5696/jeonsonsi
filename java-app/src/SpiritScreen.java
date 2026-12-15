import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 내 정령과 기록 화면: 지금 정령, 누적 응답 수와 다음 단계까지 남은 수, 불 켜진 가게 수, 정령이 자라는 길, 내 리뷰 기록
class SpiritScreen extends JPanel {
	private final AppFrame app;
	private final AppState state;
	static final Color NIGHT = new Color(13, 21, 44);
	private static final Color GOLD = new Color(255, 204, 113);
	private final JPanel bar;
	private final JLabel title;
	private Color skyTop = NIGHT;

	private static Color blend(Color a, Color b, double t) {
		t = Math.max(0, Math.min(1,t));
		t = t*t*(3-2*t);
		return new Color((int)Math.round(a.getRed()*(1-t)+b.getRed()*t),
			(int)Math.round(a.getGreen()*(1-t)+b.getGreen()*t),
			(int)Math.round(a.getBlue()*(1-t)+b.getBlue()*t));
	}

	private static Color skyColor(SpiritStage stage) {
		switch (stage) {
			case SUN: return new Color(67,91,150);
			case SUN_WAVE: return new Color(26,104,165);
			case GALAXY:
			case GALAXY_GLOW: return new Color(64,43,113);
			default: return new Color(36,49,89);
		}
	}

	private static int starCount(SpiritStage stage) {
		switch (stage) {
			case CANDLE: return 16;
			case LANTERN: return 28;
			case STAR: return 66;
			case MOON: return 75;
			case SUN:
			case SUN_WAVE: return 0;
			case GALAXY: return 94;
			case GALAXY_GLOW: return 115;
			default: throw new IllegalArgumentException(stage.name());
		}
	}

	private static Color topColor(SpiritStage stage) {
		switch (stage) {
			case SUN: return new Color(36,54,100);
			case SUN_WAVE: return new Color(17,71,128);
			case GALAXY:
			case GALAXY_GLOW: return new Color(24,18,55);
			default: return NIGHT;
		}
	}

	void updateHeader() {
		if (box.getComponentCount()<3) return;
		int y = box.getVisibleRect().y;
		int edge = box.getComponent(2).getY();
		if (edge <= 0) return;
		Color sky = skyColor(profileStage());
		Color bg = blend(blend(skyTop, sky, y/110.0), Color.WHITE, (y-edge+52)/64.0);
		boolean dark = bg.getGreen()<130;
		bar.setBackground(bg);
		title.setForeground(dark ? Color.WHITE : Style.INK);
		app.spiritHeader(bg,dark);
	}

	private final ScrollPanel box = new ScrollPanel() {
		@Override protected void paintComponent(Graphics graphics) {
			super.paintComponent(graphics);
			if (getComponentCount()<3) return;
			int h=getComponent(2).getY()+20, w=getWidth();
			int pull = Math.max(0, getOverscroll());
			if (h<=20 || w<=0 || !graphics.hitClip(0,-pull,w,h+pull)) return;
			Graphics2D g=(Graphics2D)graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			// 내용만 아래로 이동하고 하늘은 제목 아래부터 늘려 그린다.
			g.translate(0, -pull);
			g.scale(1, (h + pull) / (double) h);
			SpiritStage stage = profileStage();
			boolean day = stage == SpiritStage.SUN || stage == SpiritStage.SUN_WAVE;
			boolean noon = stage == SpiritStage.SUN_WAVE;
			boolean galaxy = stage == SpiritStage.GALAXY || stage == SpiritStage.GALAXY_GLOW;
			boolean bright = stage == SpiritStage.GALAXY_GLOW;
			if (day) {
				Color blue = noon ? new Color(50,167,246) : new Color(73,114,189);
				Color horizon = noon ? new Color(166,226,255) : new Color(255,183,154);
				g.setPaint(new GradientPaint(0,25,blue,0,h,horizon));
				g.fillRect(0,0,w,h);
				NeighborhoodMapPanel.glow(g,w-80,74,108,new Color(255,250,221),noon?.52f:.32f);
				// 글자 영역은 어둡게 유지한다.
				g.setPaint(new LinearGradientPaint(0,0,w,0,new float[]{0,.49f,.86f,1},
					new Color[]{new Color(12,34,70,237),new Color(14,44,86,192),
						new Color(20,60,110,12),new Color(20,60,110,0)}));
				g.fillRect(0,0,w,h);

			} else {
				Color base = galaxy ? new Color(23,18,57) : new Color(36,49,89);
				g.setPaint(new GradientPaint(0,0,skyTop,0,h,base));
				g.fillRect(0,0,w,h);
				if (galaxy) {
					NeighborhoodMapPanel.glow(g,w-46,51,160,new Color(134,79,217),bright?.64f:.38f);
					NeighborhoodMapPanel.glow(g,w-143,140,138,new Color(46,151,226),bright?.42f:.25f);
					NeighborhoodMapPanel.glow(g,w-6,144,105,new Color(233,116,194),bright?.36f:.17f);
				} else {
					NeighborhoodMapPanel.glow(g,w-88,76,142,new Color(110,118,224),.19f+stage.ordinal()*.019f);
				}
			}
			int stars = starCount(stage);
			double time=System.nanoTime()/1e9;
			for(int i=0;i<stars;i++){
				double x=(.5+.49*Math.sin(13.19*i+1.6))*w;
				double y=6+((i*89+37)%211)/211.*(h-28);
				if(x<w-157 && y>31 && y<129) continue;
				double pulse=.55+.4*Math.sin(time*(1+i%4*.35)+i*2.4);
				double r=(i%11==0?1.25:.65)*pulse;
				g.setColor(new Color(226,236,255,(int)(85+145*pulse)));
				g.fill(new java.awt.geom.Ellipse2D.Double(x-r,y-r,2*r,2*r));
				if(i%11==0){
					g.setStroke(new BasicStroke(.7f));
					g.draw(new java.awt.geom.Line2D.Double(x-r*2.3,y,x+r*2.3,y));
					g.draw(new java.awt.geom.Line2D.Double(x,y-r*3,x,y+r*3));
				}
			}
			// 양 끝에서 색 변화가 완만하도록 불투명도를 조절한다.
			int fade = day ? 84 : 42;
			float[] stops = {0f, .125f, .25f, .375f, .5f, .625f, .75f, .875f, 1f};
			Color[] shades = new Color[stops.length];
			for (int i=0; i<stops.length; i++) {
				float t = stops[i];
				int alpha = Math.round(255 * (1 - t*t*(3-2*t)));
				shades[i] = new Color(skyTop.getRed(),skyTop.getGreen(),skyTop.getBlue(),alpha);
			}
			g.setPaint(new LinearGradientPaint(0,0,0,fade,stops,shades));
			g.fillRect(0,0,w,fade);
			g.dispose();
		}
	};
	private final Timer skyTimer=new Timer(80,e->{
		SpiritStage stage = profileStage();
		if (stage == SpiritStage.SUN || stage == SpiritStage.SUN_WAVE) return;
		if(box.getVisibleRect().y<230 && !this.gallery.isVisible() && !this.growth.isVisible())
			box.repaint(0,0,box.getWidth(),230 + Math.max(0,box.getOverscroll()));
	});
	private final SpiritGallery gallery = new SpiritGallery();
	private final GrowthScene growth = new GrowthScene();
	private final Timer gainTimer = new Timer(16, e -> tickGain());
	private ProgressService seen;
	private boolean pending;
	private long gainStart;
	private int shownXp;
	private SpiritStage preview;

	private SpiritStage profileStage() {
		return preview == null ? SpiritStage.of(shownXp) : preview;
	}
	private JLabel xpText;
	private JComponent xpBar;
	private SpiritStage target;

	JComponent withEffects() {
		JLayeredPane layers = new JLayeredPane() {
			@Override public void doLayout() {
				SpiritScreen.this.setBounds(0,0,getWidth(),getHeight());
				gallery.setBounds(0,0,getWidth(),getHeight());
				growth.setBounds(0,0,getWidth(),getHeight());
			}
		};
		layers.add(this, JLayeredPane.DEFAULT_LAYER);
		layers.add(gallery, JLayeredPane.PALETTE_LAYER);
		layers.add(growth, JLayeredPane.MODAL_LAYER);
		return layers;
	}

	private void sync() {
		if (seen == state.progress()) return;
		gallery.setVisible(false);
		preview = null;
		seen = state.progress();
		gainTimer.stop();
		growth.cancel();
		pending = isShowing() && state.earnedXp();
		shownXp = seen.getXp() - (pending ? ProgressService.XP_PER_REVIEW : 0);
		render();
		if (isShowing()) startGain();
	}

	private void startGain() {
		if (!pending) return;
		pending = false;
		if (!state.isDemo()) scrollTop();
		gainStart = System.nanoTime();
		gainTimer.restart();
	}

	private String xpLabel() {
		return shownXp + (target == null ? "" : " / " + target.getNeed()) + " XP";
	}

	private void tickGain() {
		double t = Math.min(1, (System.nanoTime()-gainStart)/850000000.0);
		shownXp = seen.getXp() - (int)Math.round(ProgressService.XP_PER_REVIEW*(1-t)*(1-t));
		xpText.setText(xpLabel());
		xpText.setForeground(GOLD);
		xpBar.repaint();
		if (t < 1) return;
		gainTimer.stop();
		xpText.setForeground(Color.WHITE);
		if (target != null && seen.getStage() == target) {
			SpiritStage old = SpiritStage.of(seen.getXp()-ProgressService.XP_PER_REVIEW);
			growth.play(old, target, () -> render());
		}
	}

	SpiritScreen(AppFrame app, AppState state) {
		this.app = app;
		this.state = state;
		setLayout(new BorderLayout());
		setBackground(NIGHT);

		bar = new JPanel(new BorderLayout());
		bar.setBackground(NIGHT);
		bar.setBorder(new EmptyBorder(6, 16, 6, 16));
		JButton back = Style.circleButton("back");
		back.setToolTipText("뒤로");
		back.addActionListener(e -> app.goBack());
		bar.add(back, BorderLayout.WEST);
		title = new JLabel("내 정령", SwingConstants.CENTER);
		title.setFont(Style.font(17, true));
		title.setForeground(Color.WHITE);
		bar.add(title, BorderLayout.CENTER);
		JPanel spacer = new JPanel();
		spacer.setOpaque(false);
		spacer.setPreferredSize(new Dimension(38, 38));
		bar.add(spacer, BorderLayout.EAST);
		add(bar, BorderLayout.NORTH);

		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(NIGHT);
		box.setBorder(new EmptyBorder(4, 0, 0, 0));
		JScrollPane sp = Style.scroll(box);
		sp.getViewport().setBackground(Color.WHITE);
		sp.getViewport().addChangeListener(e -> updateHeader());
		add(Style.fadeTop(sp, () -> bar.getBackground(), 32), BorderLayout.CENTER);

		state.addListener(() -> sync());
		addHierarchyListener(e -> {
			if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) == 0) return;
			if (isShowing()) skyTimer.start();
			else { skyTimer.stop(); gallery.setVisible(false); }
			if (isShowing()) startGain();
			else if (gainTimer.isRunning() || growth.isVisible()) {
				gainTimer.stop();
				growth.cancel();
				shownXp = seen.getXp();
				render();
			}
		});
		sync();
	}

	// 열 때마다 맨 위에서 시작한다
	void scrollTop() {
		SwingUtilities.invokeLater(() -> ((JViewport) box.getParent()).setViewPosition(new Point(0, 0)));
	}

	// 레벨은 왼쪽에, 이름은 XP와 같은 오른쪽 끝에 고정한다.
	static JPanel stageHeading(SpiritStage stage) {
		JLabel level = Style.text("Lv." + (stage.ordinal()+1), 21, true, Color.WHITE);
		JLabel name = Style.text(stage.getTitle() + " 정령", 21, true, Color.WHITE);
		int gap = 5;
		JPanel heading = new JPanel(new BorderLayout()) {
			@Override public void setBounds(int x, int y, int width, int height) {
				if (width > 0 && width != getWidth()) {
					// 좁은 창에서도 두 글자 영역 사이에 최소 간격을 남긴다.
					int size = 21;
					while (size > 14) {
						FontMetrics fm = getFontMetrics(Style.font(size,true));
						if (fm.stringWidth(level.getText()) + gap + fm.stringWidth(name.getText()) <= width) break;
						size--;
					}
					Font font = Style.font(size,true);
					level.setFont(font);
					name.setFont(font);
				}
				super.setBounds(x,y,width,height);
			}
		};
		heading.setOpaque(false);
		heading.setAlignmentX(LEFT_ALIGNMENT);
		heading.add(level, BorderLayout.WEST);
		heading.add(name, BorderLayout.EAST);
		int height = heading.getPreferredSize().height;
		heading.setMinimumSize(new Dimension(0,height));
		heading.setMaximumSize(new Dimension(Integer.MAX_VALUE,height));
		return heading;
	}

	private void render() {
		ProgressService p = state.progress();
		SpiritStage stage = profileStage();
		skyTop = topColor(stage);
		box.setBackground(skyTop);
		box.removeAll();

		// 1. 지금 정령: 밤하늘 위에 크게
		SpiritAvatar big = avatar(136, stage);
		big.floatOnSky();
		JPanel hero = new JPanel(new BorderLayout(8, 0));
		hero.setOpaque(false);
		hero.setAlignmentX(LEFT_ALIGNMENT);
		hero.setBorder(new EmptyBorder(0,20,6,12));
		hero.add(big, BorderLayout.EAST);
		JPanel info = column();
		info.add(Box.createVerticalGlue());
		info.add(stageHeading(stage));
		info.add(Box.createVerticalStrut(9));
		SpiritStage next = preview == null ? stage.next() : null;
		target = next;
		JPanel xpLine = Style.row();
		xpLine.add(Style.text(preview != null ? "달성 완료" : next == null ? "최종 단계" : next.getTitle()+"까지", 12, true, new Color(209,222,250)));
		xpLine.add(Box.createHorizontalGlue());
		xpText = Style.text(xpLabel(), 12, true, Color.WHITE);
		xpLine.add(xpText);
		xpLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, xpLine.getPreferredSize().height));
		info.add(xpLine);
		info.add(Box.createVerticalStrut(6));
		JComponent progress = new JComponent() {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D ctx = (Graphics2D)g.create();
				ctx.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int width = Math.max(0, getWidth() - 8);
				double ratio = next == null ? 1 : Math.min(1,(double)shownXp/next.getNeed());
				int filled = (int)Math.round(width * ratio);
				ctx.setColor(new Color(66,81,119));
				ctx.fillRoundRect(2, 2, width + 4, 4, 4, 4);
				ctx.setColor(GOLD);
				ctx.fillRoundRect(2, 2, filled + 2, 4, 4, 4);
				ctx.fillOval(filled, 0, 8, 8);
				ctx.dispose();
			}
		};
		xpBar = progress;
		progress.setAlignmentX(LEFT_ALIGNMENT);
		progress.setPreferredSize(new Dimension(160,8));
		progress.setMaximumSize(new Dimension(Integer.MAX_VALUE,8));
		info.add(progress);
		info.add(Box.createVerticalGlue());
		hero.add(info);
		hero.setMaximumSize(new Dimension(Integer.MAX_VALUE,142));
		box.add(hero);
		JPanel link = column();
		link.setBorder(new EmptyBorder(0,20,16,20));
		link.add(ListScreen.mapShortcut(app, Style.text("정령의 지도 · "+p.getLitCount()+"곳", 13,true,Style.INK)));
		link.setMaximumSize(new Dimension(Integer.MAX_VALUE,link.getPreferredSize().height));
		box.add(link);

		JPanel content = new RoundPanel(Color.WHITE, 36, false) {
			@Override protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				g.setColor(Color.WHITE);
				g.fillRect(0, 18, getWidth(), getHeight()-18);
			}
		};
		content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));
		content.setBorder(new EmptyBorder(12,20,24,20));
		box.add(content);
		JPanel path = new JPanel(new GridLayout(2, 4, 6, 6));
		path.setOpaque(false);
		path.setAlignmentX(LEFT_ALIGNMENT);
		for (SpiritStage s : SpiritStage.values()) path.add(stageCell(s, shownXp >= s.getNeed(), s == stage));
		path.setMaximumSize(new Dimension(Integer.MAX_VALUE, path.getPreferredSize().height));
		JPanel heading = Style.row();
		heading.add(Style.text("성장 단계", 16, true, Style.INK));
		heading.add(Box.createHorizontalGlue());
		heading.add(Style.text((SpiritStage.of(shownXp).ordinal()+1)+" / "+SpiritStage.values().length, 12, false, Style.SUB));
		heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, heading.getPreferredSize().height));
		content.add(Box.createVerticalStrut(6));
		content.add(heading);
		content.add(Box.createVerticalStrut(8));
		content.add(path);
		content.add(Box.createVerticalStrut(12));
		content.add(Style.divider());
		JPanel help = column();
		help.add(infoLine("정령 성장", "후기 1건당 +" + ProgressService.XP_PER_REVIEW + " XP"));
		help.add(infoLine("가게 점등", "같은 가게 방문 후기 1건 또는 배달 후기 " + ProgressService.DELIVERY_TO_LIGHT + "건"));
		help.add(infoLine("거리 변화", "5 · 15 · 25 · 40 · 80곳에서 단계 상승"));
		addHelp(content, help);
		content.add(Style.divider());
		content.add(Box.createVerticalStrut(18));
		List<Experience> mine = new java.util.ArrayList<>(state.getMine());
		mine.sort((a, b) -> b.getDate().compareTo(a.getDate()));
		JPanel headingRow = Style.row();
		headingRow.add(Style.text("내 후기", 16, true, Style.INK));
		headingRow.add(Box.createHorizontalGlue());
		headingRow.add(Style.text(mine.size()+"건", 13, false, Style.SUB));
		headingRow.setMaximumSize(new Dimension(Integer.MAX_VALUE,headingRow.getPreferredSize().height));
		content.add(headingRow);
		content.add(Box.createVerticalStrut(5));
		if (mine.isEmpty()) {
			content.add(Box.createVerticalStrut(8));
			content.add(Style.text("아직 남긴 후기가 없어요.", 13, false, Style.SUB));
			content.add(Box.createVerticalStrut(16));
		}
		for (int i=0; i<mine.size(); i++) {
			if (i>0) content.add(Style.divider());
			content.add(reviewRow(mine.get(i)));
		}
		content.add(Style.divider());
		content.add(Box.createVerticalStrut(18));
		content.add(Style.text("계정", 16, true, Style.INK));
		content.add(Box.createVerticalStrut(8));
		content.add(accountCard());
		SwingUtilities.invokeLater(() -> updateHeader());
		box.revalidate();
		box.repaint();
	}

	boolean closeGallery() {
		if (!gallery.isVisible()) return false;
		gallery.setVisible(false);
		return true;
	}

	private SpiritAvatar avatar(int size, SpiritStage stage) {
		SpiritAvatar avatar = new SpiritAvatar(state, size, stage);
		avatar.enableHover();
		avatar.setToolTipText("정령 크게 보기");
		avatar.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (!gainTimer.isRunning()) gallery.open(stage, SpiritStage.of(shownXp));
			}
		});
		return avatar;
	}

	private static JPanel infoLine(String label, String value) {
		JPanel line = new RoundPanel(new Color(247,248,250), 0, false);
		line.setLayout(new BorderLayout(8,0));
		line.setBorder(new EmptyBorder(5,10,5,10));
		JLabel key = Style.text(label,12,true,Style.INK);
		key.setPreferredSize(new Dimension(62,18));
		line.add(key,BorderLayout.WEST);
		line.add(Style.wrap(value,12,false,Style.SUB));
		return line;
	}

	private JComponent reviewRow(Experience e) {
		Restaurant shop=state.getList().find(e.getShopId());
		String name=shop==null ? e.getShopId() : shop.getName();
		JPanel row=column();
		MotionButton summary=new MotionButton();
		summary.setAlignmentX(LEFT_ALIGNMENT);
		summary.setLayout(new BorderLayout(12,0));
		summary.setBorder(new EmptyBorder(12,0,12,0));
		summary.setContentAreaFilled(false);
		summary.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		summary.setMinimumSize(new Dimension(0,86));
		summary.setPreferredSize(new Dimension(260,86));
		summary.setMaximumSize(new Dimension(Integer.MAX_VALUE,86));
		summary.getAccessibleContext().setAccessibleName(name+" 후기 펼치기");
		DishIcon dish=shop==null ? null : DishIcon.forRestaurant(shop);
		summary.add(dish==null ? new IconTile("가게",Style.BG,Style.BRAND,48)
				: new JLabel(dish.icon(48)),BorderLayout.WEST);
		JPanel body=new JPanel(new BorderLayout(0,2));
		body.setOpaque(false);
		body.add(Style.text(name,14,true,Style.INK),BorderLayout.NORTH);
		String pattern=e.getDate().getYear()==state.today().getYear() ? "MM.dd" : "yyyy.MM.dd";
		String date=e.getDate().format(java.time.format.DateTimeFormatter.ofPattern(pattern));
		body.add(Style.text(e.getMode().getLabel()+" · "+date,12,false,Style.SUB));
		JPanel tags=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));
		tags.setOpaque(false);
		int shown=Math.min(2,e.getAnswers().size());
		for(int i=0;i<shown;i++){
			if(i>0)tags.add(Box.createHorizontalStrut(5));
			boolean neutral=e.isForgot() || e.isGood();
			RoundPanel tag=new RoundPanel(neutral?new Color(241,244,248):Style.BRAND_SOFT,10,false);
			tag.setLayout(new BorderLayout());
			tag.setBorder(new EmptyBorder(3,7,3,7));
			tag.add(Style.text(e.getAnswers().get(i),11,true,neutral?Style.SUB:new Color(170,72,0)));
			tags.add(tag);
		}
		if(e.getAnswers().size()>shown)
			tags.add(Style.text("  +"+(e.getAnswers().size()-shown),11,true,Style.SUB));
		JPanel caption=new JPanel(new BorderLayout(7,0));
		caption.setOpaque(false);
		caption.add(tags,BorderLayout.WEST);
		if(!e.getText().isBlank()){
			JLabel preview=Style.text("",12,false,Style.SUB);
			preview.putClientProperty("html.disable",Boolean.TRUE);
			preview.setText(e.getText().strip().replaceAll("\\s+"," "));
			caption.add(preview,BorderLayout.CENTER);
		}
		body.add(caption,BorderLayout.SOUTH);
		summary.add(body);
		Chevron arrow=new Chevron(Chevron.Dir.DOWN,Style.SUB);
		summary.add(arrow,BorderLayout.EAST);
		row.add(summary);
		JPanel details=column();
		details.setBorder(new EmptyBorder(0,12,12,0));
		details.setVisible(false);
		row.add(details);
		summary.addActionListener(event -> {
			if(details.getComponentCount()==0){
				if(shop==null || name.length()>15){
					details.add(Style.wrap(name,13,true,Style.INK));
					details.add(Box.createVerticalStrut(6));
				}
				for(String item:e.getAnswers()){
					if(!e.isGood() && !e.isForgot())
						details.add(infoLine(item,e.getLevels().getOrDefault(item,"정도 미선택")));
				}
				if(!e.getText().isBlank()){
					details.add(Box.createVerticalStrut(8));
					details.add(new WrapText(e.getText(),Style.font(13,false),Style.INK));
				}
				if(shop!=null){
					MotionButton link=new MotionButton("가게 상세 보기  ›");
					link.setAlignmentX(LEFT_ALIGNMENT);
					link.setFont(Style.font(12,true));
					link.setForeground(Style.BRAND.darker());
					link.setBorder(new EmptyBorder(9,0,4,8));
					link.setContentAreaFilled(false);
					link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
					link.addActionListener(ev->app.openDetail(shop));
					details.add(link);
				}
			}
			boolean open=!details.isVisible();
			details.setVisible(open);
			DragScroll.revealOpened(summary, details, open);
			arrow.setDir(open?Chevron.Dir.UP:Chevron.Dir.DOWN);
			summary.getAccessibleContext().setAccessibleName(name+(open?" 후기 접기":" 후기 펼치기"));
			row.revalidate();
			box.revalidate();
			box.repaint();
		});
		return row;
	}

	private JComponent accountCard() {
		RoundPanel card = new RoundPanel(Color.WHITE, 0, false);
		card.setLayout(new BorderLayout(12, 0));
		card.setBorder(new EmptyBorder(4, 0, 8, 0));
		if (state.getUser() == null) {
			card.add(Style.text("둘러보는 중", 13, false, Style.SUB));
			JButton login = ExperienceDialog.Chip.subButton("로그인");
			login.setPreferredSize(new Dimension(72,34));
			login.addActionListener(e -> app.openLogin());
			card.add(login,BorderLayout.EAST);
			return card;
		}
		JPanel left = new JPanel(new GridBagLayout());
		left.setPreferredSize(new Dimension(48,40));
		left.setOpaque(false);
		left.add(new SpiritAvatar(state, 40, SpiritStage.of(shownXp)));
		card.add(left, BorderLayout.WEST);
		JPanel mid=column();
		mid.add(Box.createVerticalGlue());
		mid.add(Style.wrap(state.getUser().maskedEmail(), 13, true, Style.INK));
		mid.add(Box.createVerticalGlue());
		card.add(mid, BorderLayout.CENTER);
		JButton out = new MotionButton("로그아웃");
		out.setFont(Style.font(12, true));
		out.setForeground(Style.SUB);
		out.setBorder(new EmptyBorder(8,6,8,0));
		out.setBorderPainted(false);
		out.setContentAreaFilled(false);
		out.setFocusPainted(false);
		out.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		out.addActionListener(e -> app.logout());
		JPanel right = new JPanel(new GridBagLayout());
		right.setOpaque(false);
		right.add(out);
		card.add(right, BorderLayout.EAST);
		return card;
	}

	private static JPanel column() {
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setOpaque(false);
		panel.setAlignmentX(LEFT_ALIGNMENT);
		return panel;
	}

	private void addHelp(JPanel parent, JComponent body) {
		MotionButton toggle = new MotionButton("정령 성장과 지도 점등 기준");
		toggle.setFont(Style.font(14,true));
		toggle.setForeground(Style.INK);
		toggle.setHorizontalAlignment(SwingConstants.LEFT);
		toggle.setAlignmentX(LEFT_ALIGNMENT);
		toggle.setBorder(new EmptyBorder(0,0,0,2));
		toggle.setContentAreaFilled(false);
		toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		toggle.setLayout(new BorderLayout());
		toggle.setPreferredSize(new Dimension(280,44));
		toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE,44));
		Chevron arrow = new Chevron(Chevron.Dir.DOWN,Style.SUB);
		toggle.add(arrow, BorderLayout.EAST);
		JPanel wrap = column();
		wrap.add(body);
		wrap.setBorder(new EmptyBorder(0, 12, 12, 0));
		wrap.setVisible(false);
		toggle.addActionListener(e -> {
			wrap.setVisible(!wrap.isVisible());
			DragScroll.revealOpened(toggle, wrap, wrap.isVisible());
			arrow.setDir(wrap.isVisible()?Chevron.Dir.UP:Chevron.Dir.DOWN);
			parent.invalidate();
			box.invalidate();
			box.revalidate();
			parent.repaint();
		});
		parent.add(toggle);
		parent.add(wrap);
	}

	// 단계 칸: 아직 못 간 단계는 흐린 그림자로
	private JComponent stageCell(SpiritStage s, boolean reached, boolean now) {
		MotionButton c = new MotionButton() {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
				int w = getWidth(), h = getHeight();
				g2.setColor(now ? new Color(255, 241, 228) : Color.WHITE);
				g2.fillRoundRect(0, 0, w, h, 14, 14);
				if (now) {
					g2.setColor(Style.BRAND);
					g2.setStroke(new BasicStroke(1.6f));
					g2.drawRoundRect(1, 1, w - 3, h - 3, 14, 14);
				}
				Image img = SpiritImages.of(s);
				int is = Math.min(w - 16, h - 34);
				if (img != null) {
					if (!reached) g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.22f));
					g2.drawImage(img, (w - is) / 2, 6, is, is, null);
					g2.setComposite(AlphaComposite.SrcOver);
				}
				g2.setFont(Style.font(11, true));
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(reached ? Style.INK : Style.SUB);
				g2.drawString(s.getTitle(), (w - fm.stringWidth(s.getTitle())) / 2, h - 18);
				g2.setFont(Style.font(10, false));
				fm = g2.getFontMetrics();
				String need = "경험치 " + s.getNeed();
				g2.setColor(Style.SUB);
				g2.drawString(need, (w - fm.stringWidth(need)) / 2, h - 5);
				g2.dispose();
			}
		};
		c.setOpaque(false);
		c.setContentAreaFilled(false);
		c.setBorderPainted(false);
		c.setEnabled(reached);
		c.getAccessibleContext().setAccessibleName(s.getTitle()+" 정령");
		if (reached) {
			c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			c.addActionListener(e -> {
				if (gainTimer.isRunning() || shownXp < s.getNeed()) return;
				preview = s == SpiritStage.of(shownXp) ? null : s;
				render();
				scrollTop();
			});
		}
		c.setPreferredSize(new Dimension(70, 92));
		return c;
	}
}
