import javax.swing.SwingUtilities;

// 앱이 시작될 때 자료 파일을 따로 읽는 스레드: 식당·리뷰, 지도 뼈대, 다른 손님 샘플, 투표, 지난번 로그인과 그 사람의 기록.
// 다 읽으면 화면 만드는 일은 스윙 스레드에 맡긴다 (스윙 부품은 스윙 스레드에서만 만지므로)
class ReviewLoadThread extends Thread {
	private AppFrame app;

	ReviewLoadThread(AppFrame app) {
		this.app = app;
	}

	@Override
	public void run() {
		try {
			// real-data 폴더(실제 식당·리뷰, Git에 올리지 않음)가 있으면 실제 자료, 없으면 저장소의 가상 자료를 쓴다
			boolean real = AppPath.file("real-data", "reviews.txt").exists();
			RestaurantList list;
			MapLayout layout;
			java.util.List<Experience> samples;
			VoteFile votes = new VoteFile();
			if (real) {
				list = new ReviewFile(AppPath.file("real-data", "reviews.txt")).read();
				layout = MapLayout.read(AppPath.file("real-data", "layout.txt"));
				samples = SampleFeedback.create(list, votes);
			} else {
				list = new ReviewFile(AppPath.file("reviews.txt")).read();
				layout = MapLayout.read(AppPath.file("map", "layout.txt"));
				samples = new ExperienceFile(AppPath.file("experiences.sample.txt")).load();
				votes.loadOthers(AppPath.file("votes.sample.txt"));
			}
			// 영업시간: 자료 폴더의 hours.txt (없으면 영업 상태를 보여 주지 않는다)
			java.util.Map<String, BusinessHours> hours = BusinessHours.load(real ? AppPath.file("real-data", "hours.txt") : AppPath.file("hours.txt"));
			for (Restaurant r : list.getAll()) r.setHours(hours.get(r.getId()));
			AppState state = new AppState(list, layout, samples, votes);   // 둘러보기로 시작
			state.setRealData(real);
			// 가상 식당 기록(S001…)이 실제 식당에 섞이지 않게 자료마다 기록 폴더를 나눈다
			AccountService accounts = new AccountService(AppPath.file("user-data"), new EmailVerifier(), real ? "hansung" : null);
			User remembered = accounts.remembered();   // 로그아웃하지 않았으면 그대로 로그인
			if (remembered != null) state.signIn(remembered, accounts.recordsOf(remembered), accounts.votesOf(remembered));
			SwingUtilities.invokeLater(() -> app.showLoaded(state, accounts));
		} catch (Exception e) {
			SwingUtilities.invokeLater(() -> app.showLoadError("자료 파일을 읽지 못했어요\n" + e.getMessage()));
		}
	}
}
