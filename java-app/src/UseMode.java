// 손님이 가게를 이용한 방식: 가서 먹었는지, 배달로 먹었는지. 방식마다 물어보는 불편 항목이 다르다
enum UseMode {
	VISIT("방문", "다녀왔어요", new String[] {"웨이팅", "좌석", "소음", "위치", "영업", "가격", "음식량", "맛", "위생", "서비스"}),
	DELIVERY("배달", "배달로 먹었어요", new String[] {"배달 지연", "음식 식음", "포장 불량", "최소 주문 금액", "가격", "음식량", "맛", "위생"});

	private final String label;      // 파일과 화면에 쓰는 이름
	private final String button;     // 상세 화면 버튼 글
	private final String[] items;    // "오늘 어땠어요?"에서 고를 수 있는 불편 항목

	UseMode(String label, String button, String[] items) {
		this.label = label;
		this.button = button;
		this.items = items;
	}

	String getLabel() { return label; }
	String getButton() { return button; }
	String[] getItems() { return items; }

	boolean offers(String item) {
		for (String key : items) if (key.equals(item)) return true;
		return false;
	}

	// 두 방식에서 모두 고를 수 있는 항목은 전체 유효 응답이 기준이다.
	static UseMode onlyFor(String item) {
		boolean visit = VISIT.offers(item), delivery = DELIVERY.offers(item);
		if (visit == delivery) return null;
		return visit ? VISIT : DELIVERY;
	}

	static UseMode of(String label) {
		for (UseMode m : values())
			if (m.label.equals(label)) return m;
		throw new IllegalArgumentException("방문 또는 배달이 아니에요: " + label);
	}
}
