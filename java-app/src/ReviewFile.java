import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

// reviews.txt를 한 줄씩 읽어 식당과 외부 리뷰를 만든다.
// 줄 맨 앞 칸으로 종류를 나눈다: 식당 / 분석 / 리뷰 (#으로 시작하는 줄과 빈 줄은 건너뛴다)
//   식당|식당 ID|이름|업종|거리(m)|사진 파일|특이점|지도 X|지도 Y|구역 ID[|주소|네이버 지도 주소]
//   분석|분석한 외부 리뷰 수 (최대 300)
//   리뷰|리뷰 ID|작성일(YYYY-MM-DD)|방문 또는 배달|별점|전문|항목=형광펜 구절|...
class ReviewFile {
	static final int MAX_ANALYZED = 300;   // 식당마다 최신 리뷰를 이만큼까지만 분석한다

	private File file;

	ReviewFile(File file) {
		this.file = file;
	}

	RestaurantList read() throws IOException {
		return read(false);
	}

	// 원문이 있으면 기존의 분류 결과를 섞지 않고 식당 정보만 사용한다.
	RestaurantList readWithRaw(File raw) throws IOException {
		if (!raw.exists()) return read();
		RestaurantList list = read(true);
		new NaverReviews().load(raw, list);
		return list;
	}

	private RestaurantList read(boolean shopsOnly) throws IOException {
		RestaurantList list = new RestaurantList();
		Restaurant restaurant = null;
		BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8));   // 윈도우에서도 한글이 깨지지 않게 UTF-8로 읽는다
		try {
			String line;
			int lineNo = 0;
			while ((line = in.readLine()) != null) {
				lineNo++;
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				String[] p = line.split("\\|");
				if (shopsOnly && !p[0].equals("식당")) continue;
				try {
					switch (p[0]) {
						case "식당":
							String[] specials = p[6].equals("-") ? new String[0] : new String[] { p[6] };
							if (list.find(p[1]) != null) throw new IOException("같은 식당 ID가 두 번 있어요: " + p[1]);
							restaurant = new Restaurant(p[1], p[2], p[3], Integer.parseInt(p[4]), empty(p[5]), specials,
									Integer.parseInt(p[7]), Integer.parseInt(p[8]), p[9]);
							if (p.length > 11) restaurant.setPlaceInfo(empty(p[10]), empty(p[11]));
							list.add(restaurant);
							break;
						case "분석":
							restaurant.setAnalyzed(Math.min(MAX_ANALYZED, Integer.parseInt(p[1])));
							break;
						case "리뷰":
							ExternalReview r = new ExternalReview(p[1], p[2], p[3], Integer.parseInt(p[4]), p[5]);
							for (int i = 6; i < p.length; i++) {
								String[] mark = p[i].split("=", 2);
								r.addMark(mark[0], mark.length > 1 ? mark[1] : "");
							}
							restaurant.addReview(r);   // 같은 리뷰 ID는 한 번만 들어간다
							break;
						default:
							throw new IOException("알 수 없는 줄 종류: " + p[0]);
					}
				} catch (RuntimeException e) {
					throw new IOException(lineNo + "번째 줄을 읽지 못했어요: " + e.getMessage());
				} catch (IOException e) {
					throw new IOException(lineNo + "번째 줄: " + e.getMessage());
				}
			}
		} finally {
			in.close();
		}
		// 분석 수보다 많이 적힌 리뷰는 오래된 것부터 버린다 (최신 리뷰만 분석했다는 규칙)
		for (Restaurant r : list.getAll())
			while (r.getReviews().size() > r.getAnalyzed())
				r.getReviews().remove(r.getReviews().size() - 1);
		return list;
	}

	// 파일에서 "-"로 적은 빈 칸은 null로 바꾼다
	private static String empty(String s) {
		return s.equals("-") ? null : s;
	}
}
