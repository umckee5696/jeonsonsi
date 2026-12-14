// 지도 이정표: 불을 켠 서로 다른 가게 수에 따라 가게 지도에 장식이 하나씩 더해진다 (앞 장식은 그대로 남는다)
enum MapMilestone {
	STREET_LIGHTS(5, "주택과 가로수, 가로등이 생겨요"),
	FLOWER_BEDS(10, "길가에 꽃과 화단이 생겨요"),
	TREES(15, "상가와 캠퍼스 시설이 들어서요"),
	ALLEY_SIGNS(20, "골목에 가로수가 늘어나요"),
	LANTERNS(25, "아파트와 다리, 산책로가 생겨요"),
	PLAZA(40, "광장과 대형 건물이 들어서고 골목 조명이 켜져요"),
	FESTIVAL(80, "등굣길 전체의 야경이 완성돼요");

	static int stage(int count) {
		if (PLAZA.reached(count)) return 5;
		if (LANTERNS.reached(count)) return 4;
		if (TREES.reached(count)) return 3;
		return STREET_LIGHTS.reached(count) ? 2 : 1;
	}

	private final int need;
	private final String text;

	MapMilestone(int need, String text) {
		this.need = need;
		this.text = text;
	}

	int getNeed() { return need; }
	String getText() { return text; }

	boolean reached(int litCount) {
		return litCount >= need;
	}

	// 아직 못 간 가장 가까운 이정표 (다 갔으면 null)
	static MapMilestone nextFor(int litCount) {
		for (MapMilestone m : values())
			if (litCount < m.need) return m;
		return null;
	}

	// before에서 after로 늘 때 새로 닿은 이정표 (없으면 null)
	static MapMilestone crossed(int before, int after) {
		MapMilestone hit = null;
		for (MapMilestone m : values())
			if (before < m.need && after >= m.need) hit = m;
		return hit;
	}
}
