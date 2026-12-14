import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

// 한 가게의 전손시 리뷰 통계: 다른 손님 샘플과 내 기록을 합쳐 센다. 외부 리뷰 숫자와 섞지 않는다.
// 한 사람이 여러 번 남길 수 있으므로 "명"이 아니라 "건"으로 센다
class ShopVoices {
	private int total;          // 전체 응답 수
	private int forgot;         // '기억 안 나요' 수 (통계에서 뺀다)
	private int good;           // '다 좋았어요' 수 (유효 응답에 넣는다)
	private final Map<UseMode, Integer> validByMode = new EnumMap<>(UseMode.class);
	private final Map<String, Integer> itemCounts = new LinkedHashMap<>();
	private final Map<String, Map<String, Integer>> levelCounts = new LinkedHashMap<>();   // 항목 → 정도 → 건수
	private final List<Experience> withText = new ArrayList<>();   // 글이 있는 응답 (최신순)

	ShopVoices(String shopId, List<Experience> all) {
		Map<String,java.time.LocalDate> latest = new LinkedHashMap<>();
		for (Experience e : all) {
			if (!e.getShopId().equals(shopId)) continue;
			total++;
			if (!e.getText().isBlank()) withText.add(e);
			if (e.isForgot()) {
				forgot++;
				continue;
			}
			validByMode.merge(e.getMode(), 1, Integer::sum);
			if (e.isGood()) {
				good++;
				continue;
			}
			for (String item : new LinkedHashSet<>(e.getAnswers())) {
				if (!e.getMode().offers(item)) continue;
				latest.merge(item, e.getDate(), (a,b) -> a.isAfter(b) ? a : b);
				itemCounts.merge(item, 1, Integer::sum);
				String lv = e.getLevels().get(item);
				if (lv == null || lv.isBlank()) lv = "세부 응답 없음";
				levelCounts.computeIfAbsent(item, k -> new LinkedHashMap<>()).merge(lv, 1, Integer::sum);
			}
		}
		withText.sort((a, b) -> b.getDate().compareTo(a.getDate()));
		ArrayList<Map.Entry<String, Integer>> list = new ArrayList<>(itemCounts.entrySet());
		list.sort((a,b) -> {
			int order = Integer.compare(b.getValue(), a.getValue());
			return order != 0 ? order : latest.get(b.getKey()).compareTo(latest.get(a.getKey()));
		});
		itemCounts.clear();
		for (Map.Entry<String, Integer> en : list) itemCounts.put(en.getKey(), en.getValue());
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

	Map<String,Integer> storyCounts() { return storyCounts(null); }

	Map<String,Integer> storyCounts(UseMode filter) {
		Map<String,Integer> counts = new LinkedHashMap<>();
		for (Experience e : withText)
			if ((filter == null || e.getMode()==filter) && !e.isGood() && !e.isForgot())
				for (String key : new LinkedHashSet<>(e.getAnswers())) counts.merge(key,1,Integer::sum);
		for (UseMode mode : UseMode.values())
			for (String key : mode.getItems()) counts.putIfAbsent(key,0);
		Map<String,Integer> sorted = new LinkedHashMap<>();
		counts.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
				.forEachOrdered(entry -> sorted.put(entry.getKey(),entry.getValue()));
		return sorted;
	}

	List<Experience> stories(Order order, java.util.Set<String> selected) {
		return stories(order,selected,null);
	}

	List<Experience> stories(Order order, java.util.Set<String> selected, UseMode mode) {
		List<Experience> result = new ArrayList<>();
		for (Experience e : withText)
			if ((mode==null || mode==e.getMode()) && (selected.isEmpty() || !java.util.Collections.disjoint(selected,e.getAnswers()))) result.add(e);
		if (order == Order.OLDEST) result.sort(java.util.Comparator.comparing(Experience::getDate));
		return result;
	}

	List<Experience> getWithText() { return withText; }
}
