import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

// 분류 전 자료: 식당 ID, 후기 ID, 날짜, 별점, 본문 (탭으로 구분). 작성자 정보는 읽지 않는다.
final class NaverReviews {
	// 먼저 후기 ID 중복을 제거하고 식당마다 원문 목록을 만든다.
	void load(File file, RestaurantList list) throws IOException {
		Map<String, List<Row>> groups = new HashMap<>();
		for (Restaurant shop : list.getAll()) groups.put(shop.getId(), new ArrayList<>());
		Set<String> seen = new HashSet<>();
		try (BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
			int lineNo = 0;
			String line;
			while ((line = in.readLine()) != null) {
				lineNo++;
				if (line.isBlank()) continue;
				String[] fields = line.split("\t", 5);
				if (fields.length != 5 || fields[1].isBlank() || !groups.containsKey(fields[0]))
					throw new IOException("네이버 후기의 식당 또는 형식 오류 (" + lineNo + "행)");
				if (!seen.add(fields[1])) continue;
				try {
					int stars = Integer.parseInt(fields[3]);
					if (stars < 0 || stars > 5) throw new IOException("별점 범위 오류 (" + lineNo + "행)");
					LocalDate date = LocalDate.parse(fields[2]);
					Row row = new Row(fields[1], date, stars, fields[4].strip());
					groups.get(fields[0]).add(row);
				} catch (java.time.format.DateTimeParseException | NumberFormatException e) {
					throw new IOException("네이버 후기 날짜 또는 별점 오류 (" + lineNo + "행)", e);
				}
			}
		}
		if (seen.isEmpty()) throw new IOException("네이버 후기 파일이 비어 있어요.");
		for (Restaurant shop : list.getAll()) analyze(shop, groups.get(shop.getId()));
	}

	private void analyze(Restaurant shop, List<Row> rows) {
		rows.sort((a, b) -> b.date().compareTo(a.date()));
		int limit = Math.min(rows.size(), ReviewFile.MAX_ANALYZED);
		int analyzed = 0;
		// 기존 집계와 동일하게 최신 300건 안에서 본문이 있는 후기만 분모에 포함한다.
		for (int i = 0; i < limit; i++) {
			Row row = rows.get(i);
			if (row.text().isBlank()) continue;
			analyzed++;
			Map<String, String> marks = ReviewClassifier.classify(row.text());
			if (marks.isEmpty()) continue;
			ExternalReview review = new ExternalReview(row.id(), row.date().toString(), "통합", row.stars(), row.text());
			// 항목이 여러 개여도 후기 객체는 한 번만 추가한다.
			for (String item : marks.keySet()) {
				review.addMark(item, marks.get(item));
			}
			shop.addReview(review);
		}
		shop.setAnalyzed(analyzed);
	}

	// 원문 파일 한 줄에 들어 있는 후기 정보
	private static final class Row {
		private final String id;
		private final LocalDate date;
		private final int stars;
		private final String text;

		Row(String id, LocalDate date, int stars, String text) {
			this.id = id;
			this.date = date;
			this.stars = stars;
			this.text = text;
		}

		public String id() { return id; }
		public LocalDate date() { return date; }
		public int stars() { return stars; }
		public String text() { return text; }

		// 같은 내용을 담은 두 객체는 같은 값으로 취급한다.
		@Override public boolean equals(Object obj) {
			if (!(obj instanceof Row)) return false;
			Row other = (Row) obj;
			return Objects.equals(id, other.id)
					&& Objects.equals(date, other.date)
					&& stars == other.stars
					&& Objects.equals(text, other.text);
		}

		@Override public int hashCode() {
			int hash = Objects.hashCode(id);
			hash = 31 * hash + Objects.hashCode(date);
			hash = 31 * hash + stars;
			hash = 31 * hash + Objects.hashCode(text);
			return hash;
		}

		@Override public String toString() {
			return "Row[id=" + id + ", date=" + date + ", stars=" + stars + ", text=" + text + "]";
		}
	}
}
