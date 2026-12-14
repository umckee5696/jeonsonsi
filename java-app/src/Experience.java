import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// 전손시 리뷰 하나: 손님이 가게를 이용한 뒤 "오늘 어땠어요?"에 남긴 답.
// 답은 세 가지 중 하나다: 다 좋았어요 / 기억 안 나요 / 불편 항목 여러 개 (항목마다 얼마나 불편했는지 하나씩)
class Experience {
	static final String GOOD = "다 좋았어요";      // 유효 응답 수에 넣는다
	static final String FORGOT = "기억 안 나요";  // 통계에서 뺀다 (보상은 같다)

	private final String id;            // 고유 제출 ID: 같은 제출이 두 번 저장되지 않게 막는다
	private final String shopId;
	private final UseMode mode;
	private final LocalDate date;       // 서울 날짜
	private final List<String> answers; // 불편 항목들, 또는 GOOD 하나, 또는 FORGOT 하나
	private final Map<String, String> levels;   // 불편 항목 → 고른 정도 (예: 웨이팅 → 30분 넘게)
	private final String text;          // 자유 글 (없으면 빈 글)

	Experience(String id, String shopId, UseMode mode, LocalDate date, List<String> answers, Map<String, String> levels, String text) {
		if (answers == null || answers.isEmpty())
			throw new IllegalArgumentException("답을 하나 이상 골라야 해요");
		boolean special = answers.contains(GOOD) || answers.contains(FORGOT);
		if (special && answers.size() > 1)
			throw new IllegalArgumentException("'다 좋았어요'와 '기억 안 나요'는 다른 답과 함께 고를 수 없어요");
		this.id = id;
		this.shopId = shopId;
		this.mode = mode;
		this.date = date;
		this.answers = Collections.unmodifiableList(new ArrayList<>(answers));
		Map<String, String> lv = new LinkedHashMap<>();
		if (!special && levels != null)
			for (String item : answers) if (levels.get(item) != null) lv.put(item, "위생".equals(item) && "많이 불편했어요".equals(levels.get(item))
					? "많이 아쉬웠어요" : levels.get(item));
		this.levels = Collections.unmodifiableMap(lv);
		this.text = text == null ? "" : text.trim();
	}

	// 정도 없이 답만 있는 리뷰 (다 좋았어요 / 기억 안 나요, 또는 예전 기록)
	Experience(String id, String shopId, UseMode mode, LocalDate date, List<String> answers, String text) {
		this(id, shopId, mode, date, answers, null, text);
	}

	static String newId() {
		return UUID.randomUUID().toString();
	}

	String getId() { return id; }
	String getShopId() { return shopId; }
	UseMode getMode() { return mode; }
	LocalDate getDate() { return date; }
	List<String> getAnswers() { return answers; }
	Map<String, String> getLevels() { return levels; }
	String getText() { return text; }

	boolean isForgot() { return answers.contains(FORGOT); }
	boolean isGood() { return answers.contains(GOOD); }

	// 불편 항목마다 정도를 골랐는가 (새로 저장하는 리뷰는 꼭 골라야 한다)
	boolean hasAllLevels() {
		if (isGood() || isForgot()) return true;
		for (String item : answers)
			if (!ComplaintLevels.isValid(item, levels.get(item))) return false;
		return true;
	}

	// 화면에 보여 줄 답 요약 (예: "웨이팅 30분 넘게, 가격 조금 비싸요" / "다 좋았어요")
	String answerText() {
		if (isGood() || isForgot()) return answers.get(0);
		List<String> parts = new ArrayList<>();
		for (String item : answers)
			parts.add(levels.containsKey(item) ? item + " " + levels.get(item) : item);
		return String.join(", ", parts);
	}

	// 파일에 적는 응답 칸: "웨이팅=30분 넘게,가격=조금 비싸요" 또는 "다 좋았어요"
	String answerField() {
		List<String> parts = new ArrayList<>();
		for (String item : answers)
			parts.add(levels.containsKey(item) ? item + "=" + levels.get(item) : item);
		return String.join(",", parts);
	}

	// 파일의 응답 칸을 읽는다. 예전 표기 "없었어요"는 "다 좋았어요"로 읽는다
	static Experience parse(String id, String shopId, UseMode mode, LocalDate date, String field, String text) {
		List<String> answers = new ArrayList<>();
		Map<String, String> levels = new LinkedHashMap<>();
		for (String part : field.split(",")) {
			String[] kv = part.split("=", 2);
			String item = kv[0].equals("없었어요") ? GOOD : kv[0];
			answers.add(item);
			if (kv.length > 1) levels.put(item, kv[1]);
		}
		return new Experience(id, shopId, mode, date, answers, levels, text);
	}
}
