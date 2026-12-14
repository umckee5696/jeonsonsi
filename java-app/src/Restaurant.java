import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

// 식당 하나: 고유 ID, 이름, 업종, 거리, 사진, 특이점, 지도 위치와 외부 리뷰 분석 결과
class Restaurant {
	private final String id;          // 정렬·재실행 뒤에도 같은 식당을 가리키는 고유 번호 (예: S001)
	private final String name;
	private final String category;
	private final int distance;       // 정문에서 걸어서 가는 거리(m)
	private final String photo;       // 음식 사진 파일 (없으면 null, 업종 기본 사진을 쓴다)
	private final String[] specials;
	private final int mapX, mapY;     // 지도 그림 위의 위치 (map/layout.txt 크기 기준)
	private final String zone;        // 지도 구역 ID (지금은 Z1 하나)
	private String address;           // 도로명 주소 (실제 자료에만 있다, 없으면 null)
	private String link;              // 네이버 지도 주소 (없으면 null)
	private BusinessHours hours;      // 영업시간 (hours.txt에 없으면 null, 영업 상태를 보여 주지 않는다)
	private int analyzed;             // 분석한 외부 리뷰 수 (방문·배달 합계)
	private final ArrayList<ExternalReview> reviews = new ArrayList<>();   // 불편을 언급한 리뷰 (최신순)

	Restaurant(String id, String name, String category, int distance, String photo, String[] specials,
			int mapX, int mapY, String zone) {
		this.id = id;
		this.name = name;
		this.category = category;
		this.distance = distance;
		this.photo = photo;
		this.specials = specials;
		this.mapX = mapX;
		this.mapY = mapY;
		this.zone = zone;
	}

	String getId() { return id; }
	BusinessHours getHours() { return hours; }
	void setHours(BusinessHours hours) { this.hours = hours; }
	String getName() { return name; }
	String getCategory() { return category; }

	// 종류 칩에 쓰는 큰 묶음. 네이버 업종(30가지 가까이)을 낱말로 골라 여덟 묶음으로 모은다
	static final String[] GROUPS = {"한식", "고기", "분식", "중식", "일식", "양식", "치킨", "카페"};

	String getGroup() {
		String c = category;
		if (c.contains("치킨") || c.contains("닭강정")) return "치킨";
		if (c.contains("카페") || c.contains("디저트")) return "카페";
		if (c.contains("육류") || c.contains("고기") || c.contains("곱창") || c.contains("막창") || c.contains("장어")
				|| c.contains("양꼬치") || c.contains("갈비")) return "고기";
		if (c.contains("중식") || c.contains("마라") || c.contains("짜장") || c.contains("짬뽕")) return "중식";
		if (c.contains("일식") || c.contains("초밥") || c.contains("생선회") || c.contains("돈가스") || c.contains("라면") || c.contains("우동")) return "일식";
		if (c.contains("양식") || c.contains("피자") || c.contains("이탈리아") || c.contains("햄버거") || c.contains("버거") || c.contains("멕시코")
				|| c.contains("샌드위치") || c.contains("스페인") || c.contains("브런치")) return "양식";
		if (c.contains("분식") || c.contains("떡볶이") || c.contains("김밥")) return "분식";
		return "한식";
	}

	// 화면에 쓰는 업종 이름 (네이버 업종의 쉼표는 가운뎃점으로: 치킨,닭강정 → 치킨·닭강정)
	String getCategoryLabel() { return category.replace(",", "·"); }
	int getDistance() { return distance; }
	String getPhoto() { return photo; }
	String[] getSpecials() { return specials; }
	int getMapX() { return mapX; }
	int getMapY() { return mapY; }
	String getZone() { return zone; }
	int getAnalyzed() { return analyzed; }
	String getAddress() { return address; }
	String getLink() { return link; }

	void setPlaceInfo(String address, String link) {
		this.address = address;
		this.link = link;
	}
	ArrayList<ExternalReview> getReviews() { return reviews; }

	void setAnalyzed(int n) {
		analyzed = n;
	}

	// 같은 ID의 리뷰는 한 번만 넣고, 날짜가 최신인 리뷰가 앞에 오게 끼워 넣는다
	boolean addReview(ExternalReview r) {
		for (ExternalReview old : reviews)
			if (old.getId().equals(r.getId())) return false;
		int i = 0;
		while (i < reviews.size() && reviews.get(i).getDate().compareTo(r.getDate()) >= 0)
			i++;
		reviews.add(i, r);
		return true;
	}

	// 불편을 하나라도 언급한 리뷰 수. 항목별 건수를 더하지 않고 리뷰를 한 번씩만 센다
	int getMentionedCount() {
		return reviews.size();
	}

	// 이 항목을 언급한 리뷰 수
	int countOf(String item) {
		int n = 0;
		for (ExternalReview r : reviews)
			if (r.mentions(item)) n++;
		return n;
	}

	// 항목별 언급 수 (많은 순)
	Map<String, Integer> itemCounts() {
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (ExternalReview r : reviews)
			for (String item : r.getMarks().keySet())
				counts.merge(item, 1, Integer::sum);
		ArrayList<Map.Entry<String, Integer>> list = new ArrayList<>(counts.entrySet());
		list.sort((a, b) -> b.getValue() - a.getValue());
		Map<String, Integer> sorted = new LinkedHashMap<>();
		for (Map.Entry<String, Integer> e : list) sorted.put(e.getKey(), e.getValue());
		return sorted;
	}

	// 이 항목을 언급한 리뷰를 화면용으로 (최신순)
	ArrayList<Quote> quotesFor(String item) {
		ArrayList<Quote> out = new ArrayList<>();
		for (ExternalReview r : reviews)
			if (r.mentions(item)) out.add(r.quoteFor(item));
		return out;
	}

	// 불편 언급 비율(%). 분석한 리뷰가 없으면 -1
	double getMentionRate() {
		return analyzed == 0 ? -1 : getMentionedCount() * 100.0 / analyzed;
	}
}
