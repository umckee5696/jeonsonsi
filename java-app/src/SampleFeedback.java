import java.time.LocalDate;
import java.util.*;

// 시연용 다른 손님 응답. 같은 가게는 실행할 때마다 같은 표본을 사용한다.
final class SampleFeedback {
	private record Example(String answer, int level, String text) {}
	private static final List<Example> examples = List.of(
		new Example(Experience.GOOD, 0, "수업 전에 들렀는데 바로 앉았어요."),
		new Example("웨이팅", 1, "점심시간에 둘이 가서 15분 정도 기다렸어요."),
		new Example(Experience.GOOD, 0, "혼자 먹기 편했어요."),
		new Example("음식량", 0, "한 끼로는 조금 가벼워서 사이드를 추가했어요."),
		new Example("가격", 0, "음료까지 더하니 예상한 금액을 조금 넘었어요."),
		new Example(Experience.GOOD, 0, "오후 두 시쯤에는 자리가 여유로웠어요."),
		new Example("좌석", 0, "가방을 놓으니 자리가 조금 좁았어요."),
		new Example(Experience.GOOD, 0, "주문하고 5분 정도 뒤에 나왔어요."),
		new Example("소음", 0, "사람이 많은 시간이라 옆자리 말소리가 들렸어요."),
		new Example(Experience.GOOD, 0, "두 명이서 한 메뉴씩 주문했어요."),
		new Example("웨이팅", 0, "앞에 한 팀 있어서 잠깐 기다렸어요."),
		new Example(Experience.GOOD, 0, "수업 끝나고 다시 들르고 싶어요."));

	static List<Experience> create(RestaurantList list, VoteFile votes) {
		List<Experience> samples = new ArrayList<>();
		for (Restaurant r : list.getAll()) {
			String id = r.getId();
			Random random = new Random(id.hashCode());
			int count = random.nextInt(9);
			List<Example> pool = new ArrayList<>(examples);
			Collections.shuffle(pool, random);
			for (int i = 0; i < count; i++) {
				Example e = pool.get(i);
				Map<String,String> levels = e.answer.equals(Experience.GOOD) ? Map.of()
						: Map.of(e.answer, ComplaintLevels.of(e.answer)[e.level]);
				samples.add(new Experience("sample-"+id+"-"+i, id, UseMode.VISIT,
						LocalDate.of(2026,12,12).minusDays(i*3 + random.nextInt(3)),
						List.of(e.answer), levels, e.text));
			}
			for (String item : r.itemCounts().keySet()) {
				Random poll = new Random((id+"|"+item).hashCode());
				if (poll.nextInt(8) == 0) continue;
				votes.get(id,item).setOthers(poll.nextInt(6),poll.nextInt(7),poll.nextInt(5));
			}
		}
		return samples;
	}
}
