import java.util.ArrayList;
import java.util.Vector;

// 식당 전체 목록: 목록에 보여 줄 식당 고르기, 검색과 정렬, 주변 평균 계산을 맡는다
class RestaurantList {
	static final int MIN_REVIEWS = 50;    // 분석한 방문 리뷰가 이보다 적으면 목록에서 숨긴다
	static final String[] SORTS = {"가까운 순", "불편 리뷰 적은 순", "불편 리뷰 많은 순", "리뷰 많은 순"};

	private Vector<Restaurant> all = new Vector<>();

	void add(Restaurant r) {
		all.add(r);
	}

	Vector<Restaurant> getAll() { return all; }

	// 이름으로 식당을 찾는다. 없으면 null
	Restaurant find(String name) {
		for (Restaurant r : all)
			if (r.getName().equals(name)) return r;
		return null;
	}

	// 목록에 보여 줄 식당 (분석한 방문 리뷰 50건 이상)
	ArrayList<Restaurant> getShown() {
		ArrayList<Restaurant> out = new ArrayList<>();
		for (Restaurant r : all)
			if (r.getVisit().getAnalyzed() >= MIN_REVIEWS) out.add(r);
		return out;
	}

	// 리뷰가 적어서 숨긴 식당 수
	int getHiddenCount() {
		return all.size() - getShown().size();
	}

	// 목록에 보이는 식당 중 이름에 key가 들어간 식당
	ArrayList<Restaurant> search(String key) {
		ArrayList<Restaurant> out = new ArrayList<>();
		for (Restaurant r : getShown())
			if (r.getName().contains(key)) out.add(r);
		return out;
	}

	// SORTS의 mode번 기준으로 정렬한 새 목록. 불편 리뷰는 건수가 아니라 비율로 비교한다 (리뷰가 많은 식당만 불리해지지 않게)
	ArrayList<Restaurant> sorted(ArrayList<Restaurant> items, int mode) {
		ArrayList<Restaurant> out = new ArrayList<>(items);
		switch (mode) {
			case 1: out.sort((a, b) -> Double.compare(a.getVisit().getExactRate(), b.getVisit().getExactRate())); break;
			case 2: out.sort((a, b) -> Double.compare(b.getVisit().getExactRate(), a.getVisit().getExactRate())); break;
			case 3: out.sort((a, b) -> b.getVisit().getAnalyzed() - a.getVisit().getAnalyzed()); break;
			default: out.sort((a, b) -> a.getDistance() - b.getDistance());
		}
		return out;
	}

	// 주변 평균(%): 목록에 나오는 식당들의 전체 불편 리뷰 비율 평균 (kind는 "방문" 또는 "배달")
	int nearAverage(String kind) {
		ArrayList<Restaurant> shown = getShown();
		if (shown.isEmpty()) return 0;
		double sum = 0;
		for (Restaurant r : shown)
			sum += r.getTab(kind).getExactRate();
		return (int) Math.round(sum / shown.size());
	}

	// 항목별 주변 평균(%): 목록에 나오는 식당마다 같은 항목의 비율을 구해 평균 낸다.
	// 그 항목이 없는 식당은 언급한 리뷰가 0건이므로 0%로 센다
	int itemAverage(String kind, String itemName) {
		ArrayList<Restaurant> shown = getShown();
		if (shown.isEmpty()) return 0;
		double sum = 0;
		for (Restaurant r : shown) {
			Weakness w = r.getTab(kind).find(itemName);
			if (w != null) sum += w.getExactRate();
		}
		return (int) Math.round(sum / shown.size());
	}

	// 파일을 다 읽은 뒤 모든 항목에 주변 평균을 넣어 둔다
	void updateAverages() {
		for (Restaurant r : all) {
			for (String kind : new String[] {"방문", "배달"}) {
				for (Weakness w : r.getTab(kind).getItems())
					w.setAvg(itemAverage(kind, w.getName()));
			}
		}
	}
}
