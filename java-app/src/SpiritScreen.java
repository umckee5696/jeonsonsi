import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 내 정령과 기록 화면: 지금 정령, 누적 응답 수와 다음 단계까지 남은 수, 불 켜진 가게 수, 정령이 자라는 길, 내 리뷰 기록
class SpiritScreen extends JPanel {
	private final AppFrame app;
	private final AppState state;
	private final JPanel box = new ScrollPanel();
	private final SpiritGallery gallery = new SpiritGallery();
	private final GrowthScene growth = new GrowthScene();
	private final Timer gainTimer = new Timer(16, e -> tickGain());
	private ProgressService seen;
	private boolean pending;
	private long gainStart;
	private int shownXp;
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
		seen = state.progress();
		gainTimer.stop();
		growth.cancel();
		pending = state.earnedXp();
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
		xpText.setForeground(new Color(175,75,6));
		xpBar.repaint();
		if (t < 1) return;
		gainTimer.stop();
		xpText.setForeground(Style.INK);
		if (target != null && seen.getStage() == target) {
			SpiritStage old = SpiritStage.of(seen.getXp()-ProgressService.XP_PER_REVIEW);
			growth.play(old, target, this::render);
		}
	}

	SpiritScreen(AppFrame app, AppState state) {
		this.app = app;
		this.state = state;
		setLayout(new BorderLayout());
		setBackground(ListScreen.HEAD_BG);

		JPanel bar = new JPanel(new BorderLayout());
		bar.setBackground(ListScreen.HEAD_BG);
		bar.setBorder(new EmptyBorder(6, 16, 6, 16));
		JButton back = Style.circleButton("back");
		back.setToolTipText("뒤로");
		back.addActionListener(e -> app.goBack());
		bar.add(back, BorderLayout.WEST);
		JLabel title = new JLabel("내 정령", SwingConstants.CENTER);
		title.setFont(Style.font(17, true));
		title.setForeground(Style.INK);
		bar.add(title, BorderLayout.CENTER);
		JPanel spacer = new JPanel();
		spacer.setOpaque(false);
		spacer.setPreferredSize(new Dimension(38, 38));
		bar.add(spacer, BorderLayout.EAST);
		add(bar, BorderLayout.NORTH);

		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ListScreen.HEAD_BG);
		box.setBorder(new EmptyBorder(4, 0, 0, 0));
		JScrollPane sp = Style.scroll(box);
		sp.getViewport().setBackground(Color.WHITE);
		add(Style.fadeTop(sp, ListScreen.HEAD_BG, 32), BorderLayout.CENTER);

		state.addListener(this::sync);
		addHierarchyListener(e -> {
			if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) == 0) return;
			if (!isShowing()) gallery.setVisible(false);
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

	private void render() {
		ProgressService p = state.progress();
		SpiritStage stage = SpiritStage.of(shownXp);
		box.removeAll();

		// 1. 지금 정령: 밤하늘 원 안에 크게
		SpiritAvatar big = avatar(104, stage);
		JPanel hero = new JPanel(new BorderLayout(18, 0));
		hero.setOpaque(false);
		hero.setAlignmentX(LEFT_ALIGNMENT);
		hero.setBorder(new EmptyBorder(8,20,18,20));
		hero.add(big, BorderLayout.EAST);
		JPanel info = column();
		info.add(Box.createVerticalGlue());
		info.add(Style.text(stage.getTitle() + " 정령", 21, true, Style.INK));
		info.add(Box.createVerticalStrut(9));
		SpiritStage next = stage.next();
		target = next;
		JPanel xpLine = Style.row();
		xpLine.add(Style.text(next == null ? "최종 단계" : next.getTitle()+"까지", 12, true, Style.INK));
		xpLine.add(Box.createHorizontalGlue());
		xpText = Style.text(xpLabel(), 12, true, Style.INK);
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
				ctx.setColor(new Color(226, 188, 153));
				ctx.fillRoundRect(2, 2, width + 4, 4, 4, 4);
				ctx.setColor(Style.BRAND);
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
		hero.setMaximumSize(new Dimension(Integer.MAX_VALUE,130));
		box.add(hero);
		JPanel link = column();
		link.setBorder(new EmptyBorder(0,20,16,20));
		link.add(ListScreen.mapShortcut(app, Style.text("빛으로 밝힌 대학가 · "+p.getLitCount()+"곳", 13,true,Style.INK)));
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
		heading.add(Style.text((stage.ordinal()+1)+" / "+SpiritStage.values().length, 12, false, Style.SUB));
		heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, heading.getPreferredSize().height));
		content.add(Box.createVerticalStrut(6));
		content.add(heading);
		content.add(Box.createVerticalStrut(8));
		content.add(path);
		content.add(Box.createVerticalStrut(12));
		content.add(Style.divider());
		MapMilestone milestone = MapMilestone.nextFor(p.getLitCount());
		JPanel help = column();
		help.add(Style.wrap("리뷰 한 번에 경험치 "+ProgressService.XP_PER_REVIEW+"을 얻어요.",12,false,Style.SUB));
		help.add(Box.createVerticalStrut(6));
		help.add(Style.wrap("가게마다 방문 1회 또는 배달 "+ProgressService.DELIVERY_TO_LIGHT+"회면 불이 켜져요.",12,false,Style.SUB));
		help.add(Box.createVerticalStrut(6));
		help.add(Style.wrap(milestone == null ? "대학가 야경을 완성했어요." : "불을 "+(milestone.getNeed()-p.getLitCount())+"곳 더 켜면 "+milestone.getText(),12,false,Style.SUB));
		addHelp(content, help);
		content.add(Style.divider());
		content.add(Box.createVerticalStrut(20));
		List<Experience> mine = new java.util.ArrayList<>(state.getMine());
		mine.sort((a, b) -> b.getDate().compareTo(a.getDate()));
		content.add(Style.text("내 기록 " + mine.size() + "건", 16, true, Style.INK));
		content.add(Box.createVerticalStrut(6));
		if (mine.isEmpty())
			content.add(Style.wrap("아직 남긴 리뷰가 없어요.", 13, false, Style.SUB));
		int n = 0;
		for (Experience e : mine) {
			if (n++ == 30) {
				content.add(Style.text("최근 30건까지 보여 줘요", 11, false, Style.SUB));
				break;
			}
			Restaurant r = state.getList().find(e.getShopId());
			RoundPanel row = new RoundPanel(Color.WHITE, 14, false);
			row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
			row.setBorder(new EmptyBorder(8, 0, 8, 0));
			row.add(Style.text((r == null ? e.getShopId() : r.getName()) + " · " + e.getMode().getLabel(), 14, true, Style.INK));
			row.add(Style.text(e.getDate().toString().replace('-', '.') + " · " + e.answerText(), 12, false, Style.SUB));
			if (!e.getText().isEmpty()) row.add(Style.wrap(e.getText(), 13, false, Style.INK));
			if (r != null) {
				row.pressableBy(row);
				row.addMouseListener(new java.awt.event.MouseAdapter() {
					@Override public void mouseClicked(java.awt.event.MouseEvent ev) { app.openDetail(r); }
				});
			}
			content.add(row);
			content.add(Box.createVerticalStrut(6));
		}
		content.add(Box.createVerticalStrut(18));
		content.add(Style.divider());
		// 5. 계정: 맨 아래에 카드로. 로그인했으면 주소와 로그아웃, 아니면 로그인 안내
		content.add(Box.createVerticalStrut(14));
		content.add(Style.text("계정", 16, true, Style.INK));
		content.add(Box.createVerticalStrut(8));
		content.add(accountCard());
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
				if (!gainTimer.isRunning()) gallery.open(stage);
			}
		});
		return avatar;
	}

	private JComponent accountCard() {
		RoundPanel card = new RoundPanel(new Color(247,248,250), 18, false);
		if (state.getUser() == null) {
			card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
			card.setBorder(new EmptyBorder(16, 16, 16, 16));
			card.add(Style.text(state.isDemo() ? "시연 모드로 보고 있어요" : "지금은 둘러보기 중이에요", 15, true, Style.INK));
			card.add(Box.createVerticalStrut(4));
			card.add(Style.wrap("로그인하면 내 기록을 남길 수 있어요.", 12, false, Style.SUB));
			card.add(Box.createVerticalStrut(12));
			JButton login = ExperienceDialog.Chip.mainButton("이메일로 시작하기");
			login.setAlignmentX(LEFT_ALIGNMENT);
			login.addActionListener(e -> app.openLogin());
			card.add(login);
			return card;
		}
		card.setLayout(new BorderLayout(12, 0));
		card.setBorder(new EmptyBorder(14, 16, 14, 14));
		JPanel left = new JPanel(new GridBagLayout());
		left.setOpaque(false);
		left.add(avatar(40, SpiritStage.of(shownXp)));   // 계정 사진 자리에 내 정령
		card.add(left, BorderLayout.WEST);
		JPanel mid = new JPanel();
		mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
		mid.setOpaque(false);
		mid.add(Style.text("로그인한 계정", 11, false, Style.SUB));
		mid.add(Box.createVerticalStrut(2));
		mid.add(Style.wrap(state.getUser().maskedEmail(), 14, true, Style.INK));   // 폭이 모자라면 줄을 바꿔 잘리지 않게
		card.add(mid, BorderLayout.CENTER);
		JButton out = new MotionButton("로그아웃") {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g2.setColor(getModel().isPressed() ? new Color(242, 244, 246) : Color.WHITE);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
				g2.setColor(new Color(222, 226, 230));
				g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
				g2.setFont(getFont());
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(Style.SUB);
				g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
				g2.dispose();
			}
		};
		out.setFont(Style.font(12, true));
		out.setPreferredSize(new Dimension(72, 34));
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
		MotionButton toggle = new MotionButton("정령과 지도는 어떻게 자라나요?");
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
	private static JComponent stageCell(SpiritStage s, boolean reached, boolean now) {
		JComponent c = new JComponent() {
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
		c.setPreferredSize(new Dimension(70, 92));
		return c;
	}
}
