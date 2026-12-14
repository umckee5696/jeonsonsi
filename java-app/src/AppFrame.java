import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.swing.*;

// 앱 창: 여러 화면을 갖고 있다가 하나씩 바꿔 보여 준다.
// 화면끼리는 서로 부르지 않고 이 창에 부탁한다. 공통 상태(AppState)는 이 창이 하나만 갖고 화면들에 나눠 준다
public class AppFrame extends JFrame {
	static final String TITLE = "전지적 손님 시점";

	private CardLayout cardLayout = new CardLayout();
	private JPanel cards = new JPanel(cardLayout);
	private String screenName = "loading";               // 지금 보이는 화면 이름
	private final Deque<String> history = new ArrayDeque<>();   // 지나온 화면 (뒤로 가기용)

	private final NavBar navBar = new NavBar(this::goHome, this::goBack);
	private final StatusBar statusBar = new StatusBar(Style.font(14, true));   // 맨 위 시각·배터리 줄
	private JLabel loadingText = Style.text("리뷰를 불러오고 있어요", 15, true, Style.SUB);
	private final Toast toast = new Toast();
	private AppState state;                              // 다 읽기 전에는 null
	private AccountService accounts;
	private LoginScreen loginScreen;
	private SchoolScreen schoolScreen;
	private ListScreen listScreen;
	private DetailScreen detailScreen;
	private ExperienceDialog editor;
	private DemoControls demoControls;
	private ReviewScreen reviewScreen;
	private MapScreen mapScreen;
	private NeighborhoodMapPanel preview;
	private SpiritScreen spiritScreen;
	private VoicesScreen voicesScreen;

	private Sound saveSound = new Sound("save.wav");   // 리뷰를 저장했을 때
	private Sound doneSound = new Sound("done.wav");   // 자료를 다 읽었을 때

	AppFrame() {
		super(TITLE);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		DragScroll.enable();   // 마우스로 끌어서 스크롤

		JPanel loading = new JPanel(new GridBagLayout());
		loading.setBackground(ListScreen.HEAD_BG);
		loading.add(loadingText);
		cards.add(loading, "loading");

		JPanel root = new JPanel(new BorderLayout());
		root.setBackground(Style.BG);
		statusBar.setBackgroundColor(ListScreen.HEAD_BG);
		root.add(statusBar, BorderLayout.NORTH);
		root.add(cards, BorderLayout.CENTER);
		root.add(navBar, BorderLayout.SOUTH);
		setContentPane(root);
		setGlassPane(toast);

		// 발표용 숨은 시연 메뉴: Ctrl+Shift+D
		root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
				KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK), "demo");
		root.getActionMap().put("demo", new AbstractAction() {
			@Override public void actionPerformed(ActionEvent e) { openDemoMenu(); }
		});

		// 갤럭시 S25 화면 크기(360×780dp)에 맞춘다. 모니터보다 크면 높이만 줄인다
		Rectangle monitor = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
		root.setPreferredSize(new Dimension(360, 780));
		pack();
		if (getHeight() > monitor.height)
			setSize(getWidth(), monitor.height);
		setMinimumSize(new Dimension(340, 560));
		setLocationRelativeTo(null);
		setVisible(true);

		new ReviewLoadThread(this).start();   // 자료 파일은 따로 읽는다
	}

	AppState getAppState() { return state; }

	// 읽기 스레드가 부른다: 다 읽은 자료로 화면을 만든다.
	// 지난번에 로그인한 사람이 있으면 바로 목록, 없으면 로그인 화면부터 보여 준다 (둘러보기도 할 수 있다)
	void showLoaded(AppState state, AccountService accounts) {
		this.state = state;
		this.accounts = accounts;
		demoControls = new DemoControls(this,state);
		navBar.demo.addActionListener(e -> demoControls.open(navBar.demo));
		navBar.demo.addComponentListener(new java.awt.event.ComponentAdapter() {
			@Override public void componentMoved(java.awt.event.ComponentEvent e) { demoControls.refresh(); }
		});
		addComponentListener(new java.awt.event.ComponentAdapter() {
			@Override public void componentResized(java.awt.event.ComponentEvent e) { demoControls.refresh(); }
		});
		loginScreen = new LoginScreen(this, state, accounts);
		cards.add(loginScreen, "login");
		schoolScreen = new SchoolScreen(this::selectHansung, this::goBack);
		cards.add(schoolScreen, "school");
		listScreen = new ListScreen(this, state);
		detailScreen = new DetailScreen(this, state);
		reviewScreen = new ReviewScreen(this);
		mapScreen = new MapScreen(this, state);
		spiritScreen = new SpiritScreen(this, state);
		voicesScreen = new VoicesScreen(this, state);
		cards.add(listScreen, "list");
		cards.add(detailScreen, "detail");
		cards.add(reviewScreen, "reviews");
		cards.add(mapScreen, "map");
		cards.add(spiritScreen.withEffects(), "spirit");
		cards.add(voicesScreen, "voices");
		state.addListener(() -> statusBar.setNote(state.isDemo() ? state.isVerifyOk() ? "시연 모드" : "시연 · 인증 실패" : null));
		showScreen(state.getUser() == null ? "login" : needsSchool() ? "school" : "list");
		doneSound.play();
	}

	void showLoadError(String message) {
		loadingText.setText(message.split("\n")[0]);
		loadingText.setToolTipText(message);
	}

	// 이름으로 화면을 바꾼다. 지금 화면은 뒤로 가기 기록에 남긴다
	void showScreen(String name) {
		if (state == null || name.equals(screenName)) return;
		if (!screenName.equals("loading")) history.push(screenName);
		switchTo(name);
	}

	void spiritHeader(Color background, boolean dark) {
		if (!"spirit".equals(screenName)) return;
		statusBar.setBackgroundColor(background);
		statusBar.setDark(dark);
	}

	private void switchTo(String name) {
		stopGain();
		closePreview();
		if (screenName.equals("map")) mapScreen.leave();   // 지도를 떠나면 움직임 타이머를 멈춘다
		screenName = name;
		if (name.equals("school")) schoolScreen.reset(needsSchool());
		if (name.equals("spirit")) spiritScreen.scrollTop();   // 내 정령 화면은 열 때마다 맨 위에서 시작한다
		statusBar.setBackgroundColor(name.equals("list") ? ListScreen.HEAD_BG
				: name.equals("spirit") ? SpiritScreen.NIGHT
				: name.equals("map") ? MapScreen.NIGHT_TOP : Color.WHITE);
		statusBar.setDark(name.equals("map") || name.equals("spirit"));
		if (name.equals("spirit")) spiritScreen.updateHeader();
		navBar.demo.setVisible(!name.equals("login") && !name.equals("school"));
		navBar.setDark(name.equals("map"));
		demoControls.refresh();
		cardLayout.show(cards, name);
	}

	// 하단 뒤로 버튼과 화면 위의 ‹ 버튼: 실제로 지나온 화면으로 한 단계씩 돌아간다
	void goBack() {
		if (editor != null) { editor.previous(); return; }
		if (closePreview()) return;
		if (screenName.equals("map") && mapScreen.closeGuide()) return;
		if (screenName.equals("spirit") && spiritScreen.closeGallery()) return;
		if (screenName.equals("school") && needsSchool()) return;
		if (state == null) return;
		if (history.isEmpty()) {
			if (!screenName.equals("list")) switchTo("list");
			return;
		}
		switchTo(history.pop());
	}

	void goHome() {
		if (editor != null) { editor.cancel(); if (editor != null) return; }
		if (screenName.equals("school") && needsSchool()) return;
		if (state == null) return;
		history.clear();
		switchTo("list");
	}

	private boolean needsSchool() {
		return state.getUser() != null && !accounts.hasSchool(state.getUser());
	}

	private void selectHansung() {
		if (!screenName.equals("school")) return;
		try {
			if (needsSchool()) accounts.selectHansung(state.getUser());
			switchTo(history.isEmpty() ? "list" : history.pop());
		} catch (java.io.IOException e) {
			showToast("학교 선택을 저장하지 못했어요. 다시 시도해 주세요.");
		}
	}

	void openDetail(Restaurant r) {
		detailScreen.showRestaurant(r);
		showScreen("detail");
	}

	// 상세 화면이 부른다: 전손시 리뷰 '자세히 보기'
	void openVoices(Restaurant r) {
		voicesScreen.show(r);
		showScreen("voices");
	}

	// 상세 화면이 부른다: 항목의 "리뷰 N건 모두 보기"
	void openReviews(Restaurant r, String item) {
		reviewScreen.showReviews(r, item);
		showScreen("reviews");
	}

	// 지도 화면을 연다. focus가 있으면 그 가게를 골라 가운데에 둔다
	void openMap(Restaurant focus) {
		showScreen("map");
		mapScreen.enter(focus);
	}

	void openSpirit() {
		if (screenName.equals("spirit")) spiritScreen.scrollTop();
		else showScreen("spirit");
	}

	// ---- 로그인 ----

	// 로그인이 필요한 일을 하려 할 때: 안내하고 로그인 화면으로
	void requireLogin() {
		showToast(AppState.NEED_LOGIN);
		loginScreen.reset();
		showScreen("login");
	}

	void openLogin() {
		loginScreen.reset();
		showScreen("login");
	}

	// 로그인 화면이 부른다: 로그인 전에 보던 화면으로 돌아간다 (처음 시작이면 목록)
	void afterLogin(String message) {
		showToast(message);
		if (needsSchool()) switchTo("school");
		else if (history.isEmpty()) switchTo("list");
		else switchTo(history.pop());
	}

	// 로그인 없이 둘러보기 (또는 로그인 화면에서 뒤로)
	void browseAsGuest() {
		if (history.isEmpty()) switchTo("list");
		else switchTo(history.pop());
	}

	void logout() {
		try {
			state.signOut();
			accounts.forget();
			showToast("로그아웃했어요. 둘러보기는 계속할 수 있어요");
			goHome();
		} catch (java.io.IOException e) {
			showToast("로그아웃하지 못했어요");
		}
	}

	// 상세 화면의 '다녀왔어요' / '배달로 먹었어요'
	void openExperience(Restaurant r, UseMode mode) {
		if (!state.canWrite()) {
			requireLogin();
			return;
		}
		String reason = state.progress().blockReason(r.getId(), state.today());
		if (reason != null) {
			showToast(reason);
			return;
		}
		ExperienceDialog form = new ExperienceDialog(this,state,r,mode);
		if (!form.verifyVisit()) return;
		editor = form;
		cards.add(form, "experience");
		cardLayout.show(cards, "experience");
		navBar.demo.setVisible(false);
	}

	void finishExperience(Restaurant r, ProgressService.Change change) {
		if (editor == null) return;
		cardLayout.show(cards, screenName);
		cards.remove(editor);
		editor = null;
		navBar.demo.setVisible(true);
		if (change == null) return;
		saveSound.play();
		if (change.newlyLit) {
			// 새로 불이 켜지면 지도로 가서 정령이 직접 불을 켜는 장면을 보여 준다
			showScreen("map");
			mapScreen.playLighting(r, change);
		} else {
			showGain(change.xpAfter - ProgressService.XP_PER_REVIEW);
		}
	}

	private final GrowthScene growth = new GrowthScene();
	private Timer gainTimer;

	private void stopGain() {
		if (gainTimer != null) gainTimer.stop();
		growth.cancel();
		if (growth.getParent() != null) {
			getLayeredPane().remove(growth);
			getLayeredPane().repaint();
		}
	}

	void showGain(int from) {
		showGain(from, "");
	}

	void showGain(int from, String message) {
		stopGain();
		ProgressService progress = state.progress();
		int to = progress.getXp();
		if (to <= from) return;
		long start = System.nanoTime();
		gainTimer = new Timer(32, e -> {
			if (progress != state.progress()) { stopGain(); return; }
			double t = Math.min(1, (System.nanoTime()-start)/850_000_000.0);
			int xp = from + (int)((to-from) * t);
			toast.show((message.isEmpty() ? "" : message + "\n") + "경험치 +" + (to-from) + "   ·   " + xp + " XP");
			if (t < 1) return;
			gainTimer.stop();
			if (SpiritStage.of(from) == progress.getStage()) return;
			toast.close();
			JLayeredPane layers = getLayeredPane();
			growth.setBounds(SwingUtilities.convertRectangle(cards.getParent(), cards.getBounds(), layers));
			layers.add(growth, JLayeredPane.POPUP_LAYER);
			growth.play(SpiritStage.of(from), progress.getStage(), this::stopGain);
		});
		gainTimer.start();
	}

	void playSave() {
		saveSound.play();
	}

	void showToast(String text) {
		toast.show(text);
	}

	void openDemoMenu() {
		if (editor != null) return;
		if (state == null) return;
		new DemoDialog(this, state).setVisible(true);
	}

	// 시연 메뉴가 부른다: 정령 단계별 불 켜기 효과를 저장 없이 미리 본다
	void previewEffect(SpiritStage stage) {
		closePreview();
		if (preview == null) preview = new NeighborhoodMapPanel(state);
		if ("map".equals(screenName)) mapScreen.getMap().cancelReveal();
		JLayeredPane layers = getLayeredPane();
		Component area = "map".equals(screenName) ? mapScreen.getMap() : cards;
		Rectangle bounds = SwingUtilities.convertRectangle(area.getParent(), area.getBounds(), layers);
		preview.setBounds(bounds);
		layers.add(preview, JLayeredPane.MODAL_LAYER);
		preview.revealCity(stage, this::closePreview);
	}

	private boolean closePreview() {
		if (preview == null || preview.getParent() == null) return false;
		preview.cancelReveal();
		getLayeredPane().remove(preview);
		getLayeredPane().repaint();
		return true;
	}

	String getScreenName() { return screenName; }
	MapScreen getMapScreen() { return mapScreen; }
	DetailScreen getDetailScreen() { return detailScreen; }
}
