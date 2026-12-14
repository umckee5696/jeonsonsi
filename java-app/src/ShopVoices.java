import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 한 가게의 전손시 리뷰 통계: 다른 손님 샘플과 내 기록을 합쳐 센다. 외부 리뷰 숫자와 섞지 않는다.
// 한 사람이 여러 번 남길 수 있으므로 "명"이 아니라 "건"으로 센다
class ShopVoices {
	private int total;          // 전체 응답 수
	private int forgot;         // '기억 안 나요' 수 (통계에서 뺀다)
	private int good;           // '다 좋았어요' 수 (유효 응답에 넣는다)
	private final Map<String, Integer> itemCounts = new LinkedHashMap<>();
	private final Map<String, Map<String, Integer>> levelCounts = new LinkedHashMap<>();   // 항목 → 정도 → 건수
	private final List<Experience> withText = new ArrayList<>();   // 글이 있는 응답 (최신순)

	ShopVoices(String shopId, List<Experience> all) {
		for (Experience e : all) {
			if (!e.getShopId().equals(shopId)) continue;
			total++;
			if (e.isForgot()) forgot++;
			else if (e.isGood()) good++;
			else for (String item : e.getAnswers()) {
				itemCounts.merge(item, 1, Integer::sum);
				String lv = e.getLevels().get(item);
				if (lv != null) levelCounts.computeIfAbsent(item, k -> new LinkedHashMap<>()).merge(lv, 1, Integer::sum);
			}
			if (!e.getText().isEmpty()) withText.add(e);
		}
		withText.sort((a, b) -> b.getDate().compareTo(a.getDate()));
		ArrayList<Map.Entry<String, Integer>> list = new ArrayList<>(itemCounts.entrySet());
		list.sort((a, b) -> b.getValue() - a.getValue());
		itemCounts.clear();
		for (Map.Entry<String, Integer> en : list) itemCounts.put(en.getKey(), en.getValue());
	}

	int getTotal() { return total; }
	int getValid() { return total - forgot; }     // 분모: '기억 안 나요'를 뺀 응답 수
	int getGood() { return good; }
	int getBad() { return getValid() - good; }   // 불편 항목을 하나라도 고른 응답 (여러 개 골라도 1건)

	// 이 항목을 고른 응답 중 가장 최근 글 (없으면 null)
	String latestTextFor(String item) {
		for (Experience e : withText) if (e.getAnswers().contains(item)) return e.getText();
		return null;
	}

	// '다 좋았어요' 응답 중 가장 최근 글 (없으면 null)
	String latestGoodText() {
		for (Experience e : withText) if (e.isGood()) return e.getText();
		return null;
	}
	int getForgot() { return forgot; }
	Map<String, Integer> getItemCounts() { return itemCounts; }

	// 항목의 정도별 건수 (선택지 순서대로, 0건은 빼고)
	Map<String, Integer> levelsOf(String item) {
		Map<String, Integer> out = new LinkedHashMap<>();
		Map<String, Integer> m = levelCounts.getOrDefault(item, new LinkedHashMap<>());
		for (String lv : ComplaintLevels.of(item)) if (m.getOrDefault(lv, 0) > 0) out.put(lv, m.get(lv));
		return out;
	}
	List<Experience> getWithText() { return withText; }
}
