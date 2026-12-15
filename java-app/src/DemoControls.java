import java.awt.*;
import java.io.IOException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class DemoControls extends JPanel {
	private final AppFrame app;
	private final AppState state;
	private final JPanel panel = new JPanel();
	private JButton anchor;
	private interface Action { void run() throws IOException; }

	DemoControls(AppFrame app, AppState state) {
		this.app = app;
		this.state = state;
		setLayout(new BorderLayout());
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setBackground(Color.WHITE);
		panel.setBorder(new EmptyBorder(12,14,12,14));
		setBorder(BorderFactory.createLineBorder(new Color(220,225,232)));
		add(panel);
		addMouseListener(new java.awt.event.MouseAdapter(){});
		state.addListener(() -> {
			if (isVisible()) SwingUtilities.invokeLater(() -> refresh());
		});
		setVisible(false);
	}

	void refresh() {
		if (!isVisible() || anchor == null) return;
		if (!anchor.isShowing()) { setVisible(false); return; }
		panel.removeAll();
		ProgressService p = state.progress();
		title("정령  ·  " + p.getStage().getTitle() + "   " + p.getXp() + " XP");
		JPanel spirits = grid(4);
		for (SpiritStage s : SpiritStage.values())
			spirits.add(button(s.getTitle(), s==p.getStage(), () -> {
				state.demoSpirit(s);
				showSpirit();
			}));
		JPanel gain = grid(2);
		gain.add(button("경험치 +10", false, () -> {
			state.demoGain();
			if (!"spirit".equals(app.getScreenName())) app.showGain(p.getXp());
		}));
		JButton up = button("다음 단계로", false, () -> {
			state.demoLevelUp();
			if (!"spirit".equals(app.getScreenName())) app.showGain(p.getXp());
		});
		up.setEnabled(p.getStage().next()!=null);
		gain.add(up);
		title("지도  ·  불 켜진 가게 " + p.getLitCount() + "곳");
		JPanel maps = grid(MapMilestone.STAGES.size());
		for (int i=0; i<MapMilestone.STAGES.size(); i++) {
			int count = MapMilestone.STAGES.get(i);
			maps.add(button((i+1)+"단계", MapMilestone.stage(p.getLitCount())==i+1, () -> showMap(count)));
		}
		JPanel actions = grid(2);
		actions.add(button("전체 점등", false, () -> showMap(state.getList().size())));
		actions.add(button("모션 다시보기", false, () -> app.previewEffect(state.progress().getStage())));
		if ("map".equals(app.getScreenName())) {
			NeighborhoodMapPanel map = app.getMapScreen().getMap();
			JPanel seasons = grid(5);
			seasons.add(button("자동", map.previewSeason()==null, () -> map.previewSeason(null)));
			for (MapSeason season : MapSeason.values())
				seasons.add(button(season.label, map.previewSeason()==season, () -> map.previewSeason(season)));
		}
		if (state.isDemo() && "detail".equals(app.getScreenName())) {
			Restaurant shop = app.getDetailScreen().getCurrent();
			if (shop != null && hasReview(shop))
				grid(1).add(button("이 가게 시연 기록 초기화", false, () -> {
					state.resetDemoShop(shop.getId());
					app.showToast("이 가게의 시연 기록을 지웠어요");
				}));
		}
		panel.add(Box.createVerticalStrut(10));
		panel.add(Style.divider());
		JPanel bottom = grid(2);
		bottom.add(button("추가 설정", false, () -> app.openDemoMenu()));
		bottom.add(button("닫기", true, () -> setVisible(false)));
		JLayeredPane layers=app.getLayeredPane();
		Point point=SwingUtilities.convertPoint(anchor,anchor.getWidth(),0,layers);
		int h=getPreferredSize().height;
		setBounds(Math.max(0,point.x-312),Math.max(0,point.y-h-6),312,h);
		revalidate();
		repaint();
	}

	private boolean hasReview(Restaurant shop) {
		for (Experience e : state.getMine()) {
			if (shop.getId().equals(e.getShopId())) return true;
		}
		return false;
	}

	private void showMap(int count) throws IOException {
		state.demoMap(count);
		if (!"map".equals(app.getScreenName())) app.showToast("불 켜진 가게 " + count + "곳");
	}

	private void showSpirit() {
		ProgressService progress = state.progress();
		if ("map".equals(app.getScreenName())) app.previewEffect(progress.getStage());
		else if (!"spirit".equals(app.getScreenName()))
			app.showToast(progress.getStage().getTitle() + " 정령 · " + progress.getXp() + " XP");
	}

	private void title(String text) {
		panel.add(Box.createVerticalStrut(6));
		panel.add(Style.text(text,13,true,Style.INK));
	}

	private JPanel grid(int columns) {
		JPanel grid = new JPanel(new GridLayout(0,columns,4,4));
		grid.setOpaque(false);
		grid.setAlignmentX(LEFT_ALIGNMENT);
		panel.add(Box.createVerticalStrut(7));
		panel.add(grid);
		return grid;
	}

	private JButton button(String text, boolean active, Action action) {
		JButton b = new MotionButton(text) {
			@Override protected void paintComponent(Graphics graphics) {
				Graphics2D g=(Graphics2D)graphics.create();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
				g.setColor(active ? Style.INK : new Color(243,245,248));
				g.fillRoundRect(0,0,getWidth(),getHeight(),12,12);
				g.dispose();
				super.paintComponent(graphics);
			}
		};
		b.setPreferredSize(new Dimension(52,32));
		b.setContentAreaFilled(false);
		b.setBorder(new EmptyBorder(0,0,0,0));
		b.setFont(Style.font(11,true));
		b.setForeground(active ? Color.WHITE : Style.INK);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.addActionListener(e -> {
			setVisible(false);
			try { action.run(); }
			catch (IOException ex) { app.showToast("시연 기록을 변경하지 못했어요"); }
		});
		return b;
	}

	void open(JButton anchor) {
		this.anchor=anchor;
		if (getParent()==null) app.getLayeredPane().add(this,JLayeredPane.DRAG_LAYER);
		setVisible(true);
		refresh();
	}
}
