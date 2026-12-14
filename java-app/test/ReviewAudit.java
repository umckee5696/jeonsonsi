import java.io.File;
import java.util.*;

// 실행 예: java -cp bin-test ReviewAudit > 판정.tsv (로컬 검증용, 원문은 출력하지 않는다)
public class ReviewAudit {
	public static void main(String[] args) throws Exception {
		File input = AppPath.file("real-data","naver-raw.tsv");
		if (!input.isFile()) throw new IllegalStateException("네이버 원문 자료가 필요합니다");
		ReviewFile file = new ReviewFile(AppPath.file("real-data","reviews.txt"));
		RestaurantList baseline = file.read();
		long start = System.nanoTime();
		RestaurantList list = file.readWithRaw(input);
		int total=0, hits=0, multiple=0, zero=0;
		Map<String,Integer> topics = new TreeMap<>();
		for (Restaurant r : list.getAll()) {
			if (r.getAnalyzed()!=baseline.find(r.getId()).getAnalyzed())
				throw new AssertionError("분모 불일치 "+r.getId());
			total += r.getAnalyzed();
			hits += r.getMentionedCount();
			if (r.getAnalyzed()>0 && r.getMentionedCount()==0) zero++;
			for (ExternalReview review : r.getReviews()) {
				if (review.getMarks().size()>1) multiple++;
				for (var e : review.getMarks().entrySet()) {
					if (e.getValue().isBlank() || !review.getText().contains(e.getValue()))
						throw new AssertionError("형광펜 원문 불일치");
					topics.merge(e.getKey(),1,Integer::sum);
				}
				System.out.println(r.getId()+"\t"+review.getId()+"\t"+String.join(",",review.getMarks().keySet()));
			}
		}
		System.err.printf("%d곳, %d건 중 %d건, 다중 %d건, 검출 없는 곳 %d곳, %.2f초%n",
				list.size(),total,hits,multiple,zero,(System.nanoTime()-start)/1e9);
		System.err.println(topics);
	}
}
