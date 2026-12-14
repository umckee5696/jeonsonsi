import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

// reviews.txt를 한 줄씩 읽어 식당, 탭, 불편 항목, 리뷰를 만든다.
// 줄 맨 앞 칸으로 종류를 나눈다: 식당 / 탭 / 항목 / 리뷰 (#으로 시작하는 줄과 빈 줄은 건너뛴다)
class ReviewFile {
	private File file;

	ReviewFile(File file) {
		this.file = file;
	}

	RestaurantList read() throws IOException {
		RestaurantList list = new RestaurantList();
		Restaurant restaurant = null;
		TabData tab = null;
		BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8));   // 윈도우에서도 한글이 깨지지 않게 UTF-8로 읽는다
		try {
			String line;
			int lineNo = 0;
			while ((line = in.readLine()) != null) {
				lineNo++;
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				String[] p = line.split("\\|");
				switch (p[0]) {
					case "식당":
						// 식당|이름|업종|거리|사진|특이점
						String[] specials = p[5].equals("-") ? new String[0] : new String[] { p[5] };
						restaurant = new Restaurant(p[1], p[2], Integer.parseInt(p[3]), empty(p[4]), specials);
						list.add(restaurant);
						break;
					case "탭":
						// 탭|방문 또는 배달|분석한 리뷰 수
						tab = new TabData(p[1], Integer.parseInt(p[2]));
						restaurant.addTab(tab);
						break;
					case "항목":
						// 항목|이름|요약 문장|사장님 한마디
						tab.addItem(new Weakness(p[1], empty(p[2]), empty(p[3]), tab.getAnalyzed()));
						break;
					case "리뷰":
						// 리뷰|별점|작성 월|전문|항목=형광펜|항목=형광펜...
						int star = Integer.parseInt(p[1]);
						for (int i = 4; i < p.length; i++) {
							String[] mark = p[i].split("=", 2);
							Weakness w = tab.find(mark[0]);
							if (w == null) throw new IOException(lineNo + "번째 줄: 없는 항목 " + mark[0]);
							w.addQuote(new Quote(p[3], mark[1], star, p[2]));
						}
						tab.countReview();
						break;
					default:
						throw new IOException(lineNo + "번째 줄을 알 수 없어요: " + p[0]);
				}
			}
		} finally {
			in.close();
		}
		list.updateAverages();
		return list;
	}

	// 파일에서 "-"로 적은 빈 칸은 null로 바꾼다
	private static String empty(String s) {
		return s.equals("-") ? null : s;
	}
}
