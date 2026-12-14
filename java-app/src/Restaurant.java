// 식당 하나: 이름, 업종, 거리, 사진, 특이점과 방문·배달 탭의 분석 결과
class Restaurant {
	private String name;
	private String category;
	private int distance;
	private String photo;      // 목록에 보여 줄 음식 사진 파일 (없으면 null, 업종 기본 사진을 쓴다)
	private String[] specials;
	private TabData visit;
	private TabData delivery;

	Restaurant(String name, String category, int distance, String photo, String... specials) {
		this.name = name;
		this.category = category;
		this.distance = distance;
		this.photo = photo;
		this.specials = specials;
	}

	String getName() { return name; }
	String getCategory() { return category; }
	int getDistance() { return distance; }
	String getPhoto() { return photo; }
	String[] getSpecials() { return specials; }
	TabData getVisit() { return visit; }
	TabData getDelivery() { return delivery; }

	// 파일에서 읽은 탭을 종류("방문"/"배달")에 맞는 자리에 넣는다
	void addTab(TabData t) {
		if (t.getKind().equals("방문")) visit = t;
		else delivery = t;
	}

	TabData getTab(String kind) {
		return kind.equals("방문") ? visit : delivery;
	}
}
