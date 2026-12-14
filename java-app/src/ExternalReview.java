import java.util.LinkedHashMap;
import java.util.Map;

// 외부에서 모은 리뷰 하나: 고유 ID, 작성일, 방문/배달, 별점, 전문, 걸린 불편 항목과 형광펜 구절.
// 한 리뷰가 여러 항목에 걸려도 리뷰는 하나다 (항목마다 한 번씩, 전체 불편에는 한 번만 센다)
class ExternalReview {
	private final String id;
	private final String date;        // 2026-10-10 형식이라 글자 순서가 곧 날짜 순서다
	private final String kind;        // "방문" 또는 "배달"
	private final int star;
	private final String text;
	private final Map<String, String> marks = new LinkedHashMap<>();   // 항목 이름 → 형광펜 구절

	ExternalReview(String id, String date, String kind, int star, String text) {
		this.id = id;
		this.date = date;
		this.kind = kind;
		this.star = star;
		this.text = text;
	}

	String getId() { return id; }
	String getDate() { return date; }
	String getKind() { return kind; }
	int getStar() { return star; }
	String getText() { return text; }
	Map<String, String> getMarks() { return marks; }

	// 같은 항목이 두 번 적혀 있으면 처음 것만 남긴다
	void addMark(String item, String phrase) {
		marks.putIfAbsent(item, phrase);
	}

	boolean mentions(String item) {
		return marks.containsKey(item);
	}

	// 항목 하나에 맞춘 화면용 리뷰 (형광펜 구절이 항목마다 다르다)
	Quote quoteFor(String item) {
		// '통합'(방문·배달 구분 없는 자료)은 표시하지 않는다
		String when = date.replace('-', '.') + (kind.equals("방문") || kind.equals("배달") ? " · " + kind : "");
		return new Quote(text, marks.get(item), star, when);
	}
}
