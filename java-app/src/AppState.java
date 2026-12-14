import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.SwingUtilities;

// 앱 전체가 함께 쓰는 상태 하나: 식당 자료, 지도 뼈대, 다른 손님 샘플, 지금 로그인한 사람과 그 사람의 기록·성장.
// 화면들은 점수를 따로 쌓지 않고 모두 이 객체에서 읽는다. 기록이 바뀌면 등록한 화면들에 알린다.
// 로그인하지 않은 손님(둘러보기)은 정보는 모두 볼 수 있지만 리뷰와 투표는 남길 수 없다
class AppState {
	static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
	static final String NEED_LOGIN = "리뷰와 투표는 로그인한 뒤 남길 수 있어요";

	private final RestaurantList list;
	private final MapLayout layout;
	private final List<Experience> samples;      // 다른 손님들의 전손시 리뷰 (시연용, 내 성장에는 넣지 않는다)
	private final VoteFile votes;                // "요즘은 어때요?" 투표 (경험치와 상관없다)
	private final List<Runnable> listeners = new ArrayList<>();

	private User user;                           // 로그인한 사람 (둘러보기면 null)
	private ExperienceFile userStore;            // 로그인한 사람의 기록 파일
	private File userVoteFile;                   // 로그인한 사람의 투표 파일
	private ExperienceFile store;                // 지금 쓰는 기록 파일 (시연 모드에서는 임시 파일, 둘러보기면 null)
	private File voteFile;                       // 지금 쓰는 투표 파일
	private List<Experience> mine = new ArrayList<>();
	private ProgressService progress = new ProgressService(mine);

	private boolean realData;       // 실제 수집 자료를 쓰는가 (아니면 가상 자료)

	// 시연 모드
	private boolean demo;
	private ProgressService lastGain;
	boolean earnedXp() { return lastGain == progress; }
	private int dayOffset;          // "다음 날"을 누른 만큼 날짜를 미룬다
	private boolean verifyOk = true; // 모의 인증 결과

	// 둘러보기 상태로 시작한다 (앱이 쓰는 생성자)
	AppState(RestaurantList list, MapLayout layout, List<Experience> samples, VoteFile votes) {
		this.list = list;
		this.layout = layout;
		this.samples = samples;
		this.votes = votes;
	}

	// 이 기록 파일의 주인으로 시작한다 (검증에서 쓰는 생성자)
	AppState(RestaurantList list, MapLayout layout, List<Experience> samples, ExperienceFile store) throws IOException {
		this(list, layout, samples, store, new VoteFile(), null);
	}

	AppState(RestaurantList list, MapLayout layout, List<Experience> samples, ExperienceFile store,
			VoteFile votes, File myVotes) throws IOException {
		this(list, layout, samples, votes);
		signIn(null, store, myVotes);
	}

	RestaurantList getList() { return list; }
	MapLayout getLayout() { return layout; }
	ProgressService progress() { return progress; }
	List<Experience> getMine() { return Collections.unmodifiableList(mine); }
	boolean isDemo() { return demo; }
	boolean isRealData() { return realData; }
	void setRealData(boolean r) { realData = r; }
	boolean isVerifyOk() { return verifyOk; }
	User getUser() { return user; }
	File getStoreFile() { return store == null ? null : store.getFile(); }

	// 리뷰·투표를 남길 수 있는가 (로그인했거나 시연 모드)
	boolean canWrite() { return store != null; }

	LocalDate today() {
		return LocalDate.now(SEOUL).plusDays(dayOffset);
	}

	// 지금 시각 (서울). 시연의 "다음 날"만큼 날짜를 미룬다
	java.time.LocalDateTime now() {
		return java.time.LocalDateTime.now(SEOUL).plusDays(dayOffset);
	}

	void addListener(Runnable r) {
		listeners.add(r);
	}

	private void changed() {
		if (SwingUtilities.isEventDispatchThread()) for (Runnable r : listeners) r.run();
		else SwingUtilities.invokeLater(this::changed);
	}

	// ---- 로그인 ----

	// 이 사람의 기록 파일로 바꾼다. 시연 중이면 시연을 먼저 끝낸다
	void signIn(User u, ExperienceFile store, File myVotes) throws IOException {
		List<Experience> loaded = new ArrayList<>(store.load());   // 읽기에 실패하면 아무것도 바꾸지 않는다
		if (myVotes != null) votes.loadMine(myVotes);
		else votes.clearMine();
		demo = false;
		dayOffset = 0;
		verifyOk = true;
		user = u;
		userStore = store;
		userVoteFile = myVotes;
		this.store = store;
		voteFile = myVotes;
		mine = loaded;
		progress = new ProgressService(mine);
		changed();
	}

	// 로그아웃: 둘러보기 상태로 돌아간다 (파일은 그대로 남는다)
	void signOut() throws IOException {
		if (demo) endDemo();
		user = null;
		userStore = null;
		userVoteFile = null;
		store = null;
		voteFile = null;
		votes.clearMine();
		mine = new ArrayList<>();
		progress = new ProgressService(mine);
		changed();
	}

	// 가게 하나의 전손시 리뷰 통계 (다른 손님 샘플 + 내 기록)
	ShopVoices voicesOf(String shopId) {
		List<Experience> all = new ArrayList<>(samples);
		all.addAll(mine);
		return new ShopVoices(shopId, all);
	}

	// 모의 인증: 방문은 가게 50m 안인지, 배달은 이 가게 주문이 끝났는지 확인하는 척한다.
	// 실제 위치·주문 정보는 읽지 않는다. 시연 메뉴에서 성공/실패를 정할 수 있다
	boolean verify(Restaurant r, UseMode mode) {
		return verifyOk;
	}

	// 전손시 리뷰 하나를 저장한다. 저장에 성공해야만 기록과 성장이 바뀐다.
	// 오늘 이미 남긴 가게이거나 같은 제출 ID면 저장하지 않는다 (연타·재시도로 두 번 받는 일을 막는다)
	synchronized ProgressService.Change submit(Experience e) throws IOException {
		if (store == null) throw new IllegalStateException(NEED_LOGIN);
		String reason = progress.blockReason(e.getShopId(), e.getDate());
		if (reason != null) throw new IllegalStateException(reason);
		if (progress.hasId(e.getId())) throw new IllegalStateException("이미 저장된 리뷰예요");
		if (!e.hasAllLevels()) throw new IllegalStateException("아쉬운 점마다 정도를 골라 주세요");
		ProgressService.Change change = progress.preview(e);
		List<Experience> next = new ArrayList<>(mine);
		next.add(e);
		store.save(next);                 // 실패하면 여기서 예외가 나고 아무것도 바뀌지 않는다
		mine = next;
		progress = new ProgressService(mine, change.xpAfter);
		lastGain = progress;
		changed();
		return change;
	}

	// 불편 항목 하나의 투표
	Votes votesOf(String shopId, String item) {
		return votes.get(shopId, item);
	}

	// "요즘은 어때요?" 버튼: 내 선택을 바꾸고 저장한다. 경험치는 주지 않는다. 저장에 실패하면 선택을 되돌린다
	synchronized boolean chooseVote(String shopId, String item, int choice) throws IOException {
		if (store == null) throw new IllegalStateException(NEED_LOGIN);
		Votes v = votes.get(shopId, item);
		int before = v.getChosen();
		if (!v.choose(choice)) return false;
		try {
			if (voteFile != null) votes.saveMine(voteFile);
		} catch (IOException ex) {
			v.setChosen(before);
			throw ex;
		}
		return true;
	}

	// ---- 시연 모드: 로그인한 사람의 파일은 건드리지 않고 임시 파일로 바꿔 쓴다 ----

	void startDemo() throws IOException {
		startDemo(false);
	}

	private void startDemo(boolean copyCurrent) throws IOException {
		if (demo) return;
		File tmp = File.createTempFile("jeonsonsi-demo", ".txt");
		tmp.deleteOnExit();
		store = new ExperienceFile(tmp);
		File vtmp = File.createTempFile("jeonsonsi-demo-votes", ".txt");
		vtmp.deleteOnExit();
		voteFile = vtmp;
		votes.loadMine(vtmp);   // 시연 중에는 내 투표가 비어 있는 상태에서 시작한다
		demo = true;
		setRecords(copyCurrent ? new ArrayList<>(mine) : new ArrayList<>());
		dayOffset = 0;
		verifyOk = true;
		changed();
	}

	void demoSpirit(SpiritStage stage) throws IOException {
		startDemo(true);
		progress = new ProgressService(mine, stage.getNeed());
		changed();
	}

	void demoLevelUp() throws IOException {
		SpiritStage next = progress.getStage().next();
		if (next == null) return;
		startDemo(true);
		progress = new ProgressService(mine, next.getNeed());
		lastGain = progress;
		changed();
	}

	void demoGain() throws IOException {
		startDemo(true);
		progress = new ProgressService(mine, progress.getXp() + ProgressService.XP_PER_REVIEW);
		lastGain = progress;
		changed();
	}

	void demoMap(int count) throws IOException {
		startDemo(true);
		int xp = progress.getXp();
		loadPreset(count, xp);
	}

	void resetDemoShop(String id) throws IOException {
		if (!demo) return;
		List<Experience> next = new ArrayList<>(mine);
		if (!next.removeIf(e -> e.getShopId().equals(id))) return;
		int removed = mine.size() - next.size();
		setRecords(next, Math.max(0, progress.getXp() - removed * ProgressService.XP_PER_REVIEW));
	}

	void endDemo() throws IOException {
		if (!demo) return;
		store.getFile().delete();
		if (voteFile != null) voteFile.delete();
		demo = false;
		dayOffset = 0;
		verifyOk = true;
		store = userStore;
		voteFile = userVoteFile;
		if (userVoteFile != null) votes.loadMine(userVoteFile);
		else votes.clearMine();
		mine = store == null ? new ArrayList<>() : new ArrayList<>(store.load());
		progress = new ProgressService(mine);
		changed();
	}

	void setVerifyOk(boolean ok) {
		verifyOk = ok;
		changed();
	}

	void nextDay() {
		dayOffset++;
		changed();
	}

	// 서로 다른 가게 n곳을 하루에 한 곳씩 다녀온 상태 (가까운 가게부터). 한 번 더 다녀오면 다음 변화가 보인다
	void loadPreset(int n) throws IOException {
		loadPreset(n, null);
	}

	private void loadPreset(int n, Integer xp) throws IOException {
		if (!demo) throw new IllegalStateException("시연 모드가 필요해요");
		ArrayList<Restaurant> shops = list.sorted(new ArrayList<>(list.getAll()), 0);
		List<Experience> recs = new ArrayList<>();
		LocalDate today = today();
		for (int i = 0; i < n && i < shops.size(); i++)
			recs.add(new Experience(Experience.newId(), shops.get(i).getId(), UseMode.VISIT, today.minusDays(n - i),
					List.of(Experience.GOOD), ""));
		setRecords(recs, xp);
	}

	// 가장 가까운 가게에 배달 1번만 남긴 상태
	void loadDeliveryOnce() throws IOException {
		Restaurant first = list.sorted(new ArrayList<>(list.getAll()), 0).get(0);
		List<Experience> recs = new ArrayList<>();
		recs.add(new Experience(Experience.newId(), first.getId(), UseMode.DELIVERY, today().minusDays(1),
				List.of(Experience.GOOD), ""));
		setRecords(recs);
	}

	private void setRecords(List<Experience> recs) throws IOException {
		setRecords(recs, null);
	}

	private void setRecords(List<Experience> recs, Integer xp) throws IOException {
		store.save(recs);
		mine = recs;
		progress = xp == null ? new ProgressService(mine) : new ProgressService(mine, xp);
		changed();
	}
}
