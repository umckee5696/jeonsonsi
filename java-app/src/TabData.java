import java.util.ArrayList;

// 방문 또는 배달 탭 하나의 분석 결과
class TabData {
	private String kind;                                     // "방문" 또는 "배달"
	private int analyzed;                                    // 분석한 리뷰 수
	private int mentioned = 0;                               // 불편을 하나라도 언급한 리뷰 수 (파일에서 센다)
	private ArrayList<Weakness> items = new ArrayList<>();

	TabData(String kind, int analyzed) {
		this.kind = kind;
		this.analyzed = analyzed;
	}

	String getKind() { return kind; }
	int getAnalyzed() { return analyzed; }
	int getMentioned() { return mentioned; }
	ArrayList<Weakness> getItems() { return items; }

	void addItem(Weakness w) {
		items.add(w);
	}

	// 불편을 언급한 리뷰를 하나 읽을 때마다 부른다 (여러 불편에 걸려도 한 번만 센다)
	void countReview() {
		mentioned++;
	}

	// 이름으로 항목을 찾는다. 없으면 null
	Weakness find(String name) {
		for (Weakness w : items)
			if (w.getName().equals(name)) return w;
		return null;
	}

	// 전체 불편 리뷰 비율(%) = 불편을 하나라도 언급한 리뷰 수 ÷ 분석한 리뷰 수
	double getExactRate() {
		return mentioned * 100.0 / analyzed;
	}

	int getRate() {
		return (int) Math.round(getExactRate());
	}

	ArrayList<Weakness> getMore() {
		return byLevel(Level.MORE);
	}

	// 같은 단계의 항목을 주변과 차이가 큰 순서로 모은다
	ArrayList<Weakness> byLevel(Level lv) {
		ArrayList<Weakness> out = new ArrayList<>();
		for (Weakness w : items)
			if (w.getLevel() == lv) out.add(w);
		out.sort((a, b) -> Math.abs(b.getDiff()) - Math.abs(a.getDiff()));
		return out;
	}

	// 주변보다 많은 불만 중 차이가 가장 큰 것 (목록 배지에 쓴다). 없으면 null
	Weakness getTopMore() {
		Weakness top = null;
		for (Weakness w : items)
			if (w.getLevel() == Level.MORE && (top == null || w.getDiff() > top.getDiff())) top = w;
		return top;
	}

	// 가장 큰 막대 값: 이 탭의 항목 비율과 주변 평균 중 가장 큰 값
	int getMaxRate() {
		int max = 0;
		for (Weakness w : items)
			max = Math.max(max, Math.max(w.getRate(), w.getAvg()));
		return max;
	}
}
