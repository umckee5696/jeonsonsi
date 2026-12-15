import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 한 가게의 전손시 리뷰 통계: 다른 손님 샘플과 내 기록을 합쳐 센다. 외부 리뷰 숫자와 섞지 않는다.
// 한 사람이 여러 번 남길 수 있으므로 "명"이 아니라 "건"으로 센다
class ShopVoices {
	private int total;          // 전체 응답 수
	private int forgot;         // '기억 안 나요' 수 (통계에서 뺀다)
	private int good;           // '다 좋았어요' 수 (유효 응답에 넣는다)
	private final Map<UseMode, Integer> validByMode = new EnumMap<>(UseMode.class);
	private final Map<String, Integer> itemCounts;
	private final Map<String, Map<String, Integer>> levelCounts = new LinkedHashMap<>();   // 항목 → 정도 → 건수
	private final List<Experience> withText = new ArrayList<>();   // 글이 있는 응답 (최신순)

	ShopVoices(String shopId, List<Experience> all) {
		Map<String, Integer> counts = new LinkedHashMap<>();
		Map<String, LocalDate> latest = new LinkedHashMap<>();
		for (Experience e : all) {
			if (!e.getShopId().equals(shopId)) continue;

			total++;
			// '기억 안 나요'를 골라도 작성한 글은 목록에 보여 준다.
			if (!e.getText().isBlank()) withText.add(e);
			if (e.isForgot()) {
				forgot++;
				continue;
			}

			UseMode mode = e.getMode();
			validByMode.put(mode, validByMode.getOrDefault(mode, 0) + 1);
			if (e.isGood()) {
				good++;
				continue;
			}

			// 복수 선택은 항목별로 집계하되 같은 항목은 한 응답에서 한 번만 센다.
			for (String item : new LinkedHashSet<>(e.getAnswers())) {
				if (!mode.offers(item)) continue;
				counts.put(item, counts.getOrDefault(item, 0) + 1);
				countLevel(item, e.getLevels().get(item));

				LocalDate lastDate = latest.get(item);
				if (lastDate == null || !lastDate.isAfter(e.getDate())) {
					latest.put(item, e.getDate());
				}
			}
		}
		withText.sort((a, b) -> b.getDate().compareTo(a.getDate()));
		itemCounts = sortedCounts(counts, latest);
	}

	// 예를 들어 웨이팅을 선택한 사람들의 응답을 시간 구간별로 나눈다.
	private void countLevel(String item, String level) {
		if (level == null || level.isBlank()) level = "세부 응답 없음";
		Map<String, Integer> counts = levelCounts.get(item);
		if (counts == null) {
			counts = new LinkedHashMap<>();
			levelCounts.put(item, counts);
		}
		counts.put(level, counts.getOrDefault(level, 0) + 1);
	}

	// 건수가 같으면 요약은 최근 언급 순, 글 필터는 원래 순서를 유지한다.
	private static Map<String, Integer> sortedCounts(Map<String, Integer> counts, Map<String, LocalDate> latest) {
		List<String> items = new ArrayList<>(counts.keySet());
		items.sort((a, b) -> {
			int order = Integer.compare(counts.get(b), counts.get(a));
			if (order != 0 || latest == null) return order;
			return latest.get(b).compareTo(latest.get(a));
		});
		Map<String, Integer> sorted = new LinkedHashMap<>();
		for (String item : items) sorted.put(item, counts.get(item));
		return sorted;
	}

	int getTotal() { return total; }
	int getValid() { return total - forgot; }     // 분모: '기억 안 나요'를 뺀 응답 수
	int validFor(String item) {
		UseMode mode = UseMode.onlyFor(item);
		return mode == null ? getValid() : validByMode.getOrDefault(mode, 0);
	}
	int getGood() { return good; }
	int getBad() { return getValid() - good; }   // 불편 항목을 하나라도 고른 응답 (여러 개 골라도 1건)

	int getForgot() { return forgot; }
	Map<String, Integer> getItemCounts() { return itemCounts; }

	// 같은 선택지는 한 줄로 합치고, 예전 시간 구간은 새 구간으로 추정하지 않는다.
	Map<String, Integer> levelsOf(String item) {
		Map<String, Integer> out = new LinkedHashMap<>();
		for (UseMode mode : UseMode.values()) {
			if (!mode.offers(item)) continue;
			for (String lv : ComplaintLevels.of(mode,item)) out.put(lv, 0);
		}
		out.putAll(levelCounts.getOrDefault(item, Map.of()));
		return out;
	}
	enum Order {
		LATEST("최신순"), OLDEST("오래된순");
		final String label;
		Order(String label) { this.label = label; }
	}

	Map<String, Integer> storyCounts() {
		return storyCounts(null);
	}

	// 필터의 건수는 글이 있는 후기만 대상으로 한다.
	Map<String, Integer> storyCounts(UseMode filter) {
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (Experience e : withText) {
			if (filter != null && e.getMode() != filter) continue;
			if (e.isGood() || e.isForgot()) continue;
			for (String item : new LinkedHashSet<>(e.getAnswers())) {
				counts.put(item, counts.getOrDefault(item, 0) + 1);
			}
		}

		// 글이 없는 항목도 0건으로 표시한다. 동점이면 처음 등장한 순서를 유지한다.
		for (UseMode mode : UseMode.values()) {
			for (String item : mode.getItems()) counts.putIfAbsent(item, 0);
		}
		return sortedCounts(counts, null);
	}

	List<Experience> stories(Order order, Set<String> selected) {
		return stories(order, selected, null);
	}

	List<Experience> stories(Order order, Set<String> selected, UseMode mode) {
		List<Experience> result = new ArrayList<>();
		for (Experience e : withText) {
			if (mode != null && mode != e.getMode()) continue;
			// 여러 항목 중 하나만 일치해도 보여 준다.
			if (!selected.isEmpty() && Collections.disjoint(selected, e.getAnswers())) continue;
			result.add(e);
		}
		if (order == Order.OLDEST) {
			result.sort((a, b) -> a.getDate().compareTo(b.getDate()));
		}
		return result;
	}

	List<Experience> getWithText() { return withText; }
}
