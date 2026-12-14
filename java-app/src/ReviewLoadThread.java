import javax.swing.SwingUtilities;

// 앱이 시작될 때 리뷰 파일과 참여 숫자 파일을 따로 읽는 스레드.
// 다 읽으면 화면 만드는 일은 스윙 스레드에 맡긴다 (스윙 부품은 스윙 스레드에서만 만지므로)
class ReviewLoadThread extends Thread {
	private AppFrame app;

	ReviewLoadThread(AppFrame app) {
		this.app = app;
	}

	@Override
	public void run() {
		try {
			RestaurantList list = new ReviewFile(AppPath.file("reviews.txt")).read();
			new VoteFile(AppPath.file("votes.txt")).load(list);
			SwingUtilities.invokeLater(() -> app.showLoaded(list));
		} catch (Exception e) {
			SwingUtilities.invokeLater(() -> app.showLoadError("리뷰 파일을 읽지 못했어요\n" + e.getMessage()));
		}
	}
}
