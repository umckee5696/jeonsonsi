import java.awt.*;
import java.io.IOException;
import javax.swing.*;

// 앱 창: 목록·상세·리뷰 세 화면을 갖고 있다가 하나씩 바꿔 보여 준다.
// 화면끼리는 서로 부르지 않고 이 창에 부탁한다
public class AppFrame extends JFrame {
	private CardLayout cardLayout = new CardLayout();
	private JPanel cards = new JPanel(cardLayout);
	private String screenName = "loading";   // 지금 보이는 화면 이름

	private final StatusBar statusBar = new StatusBar(Style.font(14, true));   // 맨 위 시각·배터리 줄
	private JLabel loadingText = Style.text("리뷰를 불러오고 있어요", 15, true, Style.SUB);   // 파일을 읽는 동안 보이는 글
	private RestaurantList list;              // 파일에서 읽은 식당 전체 (다 읽기 전에는 null)
	private ListScreen listScreen;
	private DetailScreen detailScreen;
	private ReviewScreen reviewScreen;
	private LocationScreen locationScreen;

	private VoteFile voteFile = new VoteFile(AppPath.file("votes.txt"));
	private Sound saveSound = new Sound("save.wav");   // 참여 버튼을 눌러 저장했을 때
	private Sound doneSound = new Sound("done.wav");   // 자료를 다 읽었을 때

	AppFrame() {
		super("가기전에");
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		DragScroll.enable();   // 마우스로 끌어서 스크롤

		// 파일을 읽는 동안은 목록 머리와 같은 살구색 바탕에 안내 글만 보여 준다
		JPanel loading = new JPanel(new GridBagLayout());
		loading.setBackground(ListScreen.HEAD_BG);
		loading.add(loadingText);
		cards.add(loading, "loading");

		JPanel root = new JPanel(new BorderLayout());
		root.setBackground(Style.BG);
		statusBar.setBackgroundColor(ListScreen.HEAD_BG);   // 처음 화면은 목록
		root.add(statusBar, BorderLayout.NORTH);
		root.add(cards, BorderLayout.CENTER);
		root.add(new NavBar(() -> showScreen("list"), this::goBack), BorderLayout.SOUTH);
		setContentPane(root);

		// 갤럭시 S25 화면 크기(360×780dp)에 맞춘다. 모니터보다 크면 높이만 줄인다
		Rectangle monitor = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
		root.setPreferredSize(new Dimension(360, 780));
		pack();
		if (getHeight() > monitor.height)
			setSize(getWidth(), monitor.height);
		setMinimumSize(new Dimension(340, 560));
		setLocationRelativeTo(null);
		setVisible(true);

		new ReviewLoadThread(this).start();   // 리뷰 파일은 따로 읽는다
	}

	// 읽기 스레드가 부른다: 다 읽은 자료로 화면을 만들고 목록을 보여 준다
	void showLoaded(RestaurantList list) {
		this.list = list;
		listScreen = new ListScreen(this, list);
		detailScreen = new DetailScreen(this, list);
		reviewScreen = new ReviewScreen(this);
		locationScreen = new LocationScreen(this);
		cards.add(listScreen, "list");
		cards.add(detailScreen, "detail");
		cards.add(reviewScreen, "reviews");
		cards.add(locationScreen, "location");
		showScreen("list");
		doneSound.play();
	}

	// 읽기 스레드가 부른다: 파일을 못 읽었으면 안내 글을 바꾼다
	void showLoadError(String message) {
		loadingText.setText(message.split("\n")[0]);
		loadingText.setToolTipText(message);
	}

	// 이름으로 화면을 바꾼다 ("list", "detail", "reviews", "location")
	void showScreen(String name) {
		if (list == null) return;   // 아직 자료를 읽는 중
		screenName = name;
		statusBar.setBackgroundColor(name.equals("list") ? ListScreen.HEAD_BG : Color.WHITE);
		cardLayout.show(cards, name);
	}

	// 하단 뒤로 버튼: 리뷰 전체 → 상세 → 목록 순서로 한 단계씩 돌아간다
	void goBack() {
		showScreen(screenName.equals("reviews") ? "detail" : "list");   // 위치 설정에서 뒤로 가면 목록
	}

	// 목록 화면이 부른다: 식당 카드를 누르면 상세 화면으로
	void openDetail(Restaurant r) {
		detailScreen.showRestaurant(r);
		showScreen("detail");
	}

	// 상세 화면이 부른다: "리뷰 N건 모두 보기"를 누르면 리뷰 화면으로
	void openReviews(Restaurant r, String kind, Weakness w) {
		reviewScreen.showReviews(r, kind, w);
		showScreen("reviews");
	}

	// 목록 화면이 부른다: 위의 주소를 누르면 위치 설정 화면으로
	void openLocation() {
		locationScreen.reset();
		showScreen("location");
	}

	// 위치 설정 화면이 부른다: 장소를 고르면 목록 머리에 표시하고 목록으로 돌아간다
	void setPlace(String name) {
		listScreen.setPlace(name);
		showScreen("list");
	}

	// "요즘은 어때요?" 버튼이 부른다: 바뀐 숫자를 votes.txt에 저장하고 확인음을 낸다
	void saveVotes() {
		try {
			voteFile.save(list);
			saveSound.play();
		} catch (IOException e) {
			JOptionPane.showMessageDialog(this, "참여 결과를 저장하지 못했어요.\n" + e.getMessage());
		}
	}
}
