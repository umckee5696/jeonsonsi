// 지도 이정표: 불을 켠 서로 다른 가게 수에 따라 가게 지도에 장식이 하나씩 더해진다 (앞 장식은 그대로 남는다)
enum MapMilestone {
	STREET_LIGHTS(5, "큰길을 따라 가로등이 켜져요"),
	FLOWER_BEDS(10, "길가에 화단이 생겨요"),
	CAMPUS(15, "도서관과 본관이 환해져요"),
	ALLEY_SIGNS(20, "길가에 나무가 늘어나요"),
	LANTERNS(25, "성북천에 다리 불빛이 비쳐요"),
	PLAZA(40, "광장과 대형 건물이 들어서요"),
	FESTIVAL(80, "대학가 빛 축제가 열려요");

	// 화단과 골목 나무는 단계 사이에 추가되는 장식이다.
	static final java.util.List<Integer> STAGES = java.util.List.of(0, STREET_LIGHTS.need,
			CAMPUS.need, LANTERNS.need, PLAZA.need, FESTIVAL.need);

	static int stage(int count) {
		for (int i = STAGES.size() - 1; i > 0; i--)
			if (count >= STAGES.get(i)) return i + 1;
		return 1;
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
