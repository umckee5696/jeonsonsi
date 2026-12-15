import java.util.ArrayList;
import java.util.Vector;
import java.util.Map;

// 식당 전체 목록: ID로 찾기, 검색, 정렬을 맡는다. 리뷰가 적은 식당도 모두 보여 준다
class RestaurantList {
	static final String[] SORTS = {"가까운 순", "아쉬운 점 적은 순", "아쉬운 점 많은 순", "리뷰 많은 순",
			"아쉬운 점 적은 순", "아쉬운 점 많은 순", "후기 많은 순"};
	static final int FIRST_GUEST = 4;
	static boolean guest(int mode) { return mode >= FIRST_GUEST; }
	static boolean byRate(int mode) { return mode == 1 || mode == 2 || mode == 4 || mode == 5; }
	static int minimum(int mode) { return guest(mode) ? 5 : 10; }

	static int count(Restaurant r, int mode, Map<Restaurant, ShopVoices> voices) {
		return guest(mode) ? voices.get(r).getValid() : r.getAnalyzed();
	}

	private static int sampleGroup(int n, int mode) {
		// 비율을 비교할 때 표본이 적은 가게는 뒤로, 후기가 없는 가게는 맨 뒤로 보낸다.
		if (n == 0) return 2;
		if (n < minimum(mode)) return 1;
		return 0;
	}

	private Vector<Restaurant> all = new Vector<>();

	void add(Restaurant r) {
		all.add(r);
	}

	Vector<Restaurant> getAll() { return all; }

	int size() { return all.size(); }

	// ID로 식당을 찾는다. 없으면 null
	Restaurant find(String id) {
		for (Restaurant r : all)
			if (r.getId().equals(id)) return r;
		return null;
	}

	// 이름이나 업종에 key가 들어간 식당
	ArrayList<Restaurant> search(String key) {
		ArrayList<Restaurant> out = new ArrayList<>();
		for (Restaurant r : all)
			if (key.isEmpty() || r.getName().contains(key) || r.getCategory().contains(key)) out.add(r);
		return out;
	}

	// SORTS의 mode번 기준으로 정렬한 새 목록. 같은 값이면 거리, 그다음 ID 순서로 놓아 매번 같은 순서가 된다.
	// 불편 언급은 비율로 비교한다 (리뷰가 많은 식당만 불리해지지 않게). 분석한 리뷰가 없는 식당은 맨 뒤
	ArrayList<Restaurant> sorted(ArrayList<Restaurant> items, int mode) {
		if (guest(mode)) throw new IllegalArgumentException("정령들의 후기 집계가 필요합니다");
		return sorted(items, mode, Map.of());
	}

	ArrayList<Restaurant> sorted(ArrayList<Restaurant> items, int mode, Map<Restaurant, ShopVoices> voices) {
		ArrayList<Restaurant> out = new ArrayList<>(items);
		out.sort((a, b) -> {
			int c = 0;
			int na = count(a, mode, voices);
			int nb = count(b, mode, voices);
			if (byRate(mode)) {
				c = Integer.compare(sampleGroup(na, mode), sampleGroup(nb, mode));
				if (c == 0 && na > 0) {
					int badA = guest(mode) ? voices.get(a).getBad() : a.getMentionedCount();
					int badB = guest(mode) ? voices.get(b).getBad() : b.getMentionedCount();
					// 두 비율을 나누어 반올림하지 않고 분자에 상대의 분모를 곱해 비교한다.
					c = Long.compare((long) badA * nb, (long) badB * na);
					if (mode == 2 || mode == 5) c = -c;
				}
			} else if (mode == 3 || mode == 6) {
				c = Integer.compare(nb, na);
			}
			if (c == 0) c = a.getDistance() - b.getDistance();
			if (c == 0) c = a.getId().compareTo(b.getId());
			return c;
		});
		return out;
	}
}
