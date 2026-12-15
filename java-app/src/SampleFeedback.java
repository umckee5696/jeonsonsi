import java.time.LocalDate;
import java.util.*;

// 시연용 다른 손님 응답. 같은 가게는 실행할 때마다 같은 표본을 사용한다.
final class SampleFeedback {
	private static Example delivered(String answer, int level, String text) {
		return new Example(answer, level, text, UseMode.DELIVERY);
	}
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

	// 가까운 순 첫 세 곳은 짧은 글부터 긴 글까지 비교할 수 있도록 구성한다.
	private static List<Example> stories(String id) {
		switch (id) {
			case "N32430405": return List.of(
				new Example(Experience.GOOD,0,"공강이 30분밖에 없어서 밥버거 하나 포장했어요. 강의실까지 걸어가서 먹었는데도 밥이 따뜻했고, 숟가락으로 비벼 먹으니 마지막까지 속재료가 골고루 섞여서 좋았어요."),
				new Example("웨이팅",0,"열두 시 조금 넘어 갔더니 포장 주문이 몰려서 8분쯤 기다렸어요."),
				new Example(Experience.GOOD,0,"참치에 계란 추가 추천!"),
				delivered("최소 주문 금액",1,"혼자 먹을 거라 밥버거 하나만 시키고 싶었는데 금액을 맞추기가 애매했어요. 결국 동기랑 같이 주문했어요."),
				new Example(Experience.GOOD,0,"매운 거 잘 못 먹는 편인데 참치랑 김치 조합이 딱 좋았어요."),
				new Example("좌석",0,"큰 가방 들고 가면 옆에 둘 자리가 조금 부족해요."),
				delivered(Experience.GOOD,0,"세 개 시켰는데 포장마다 메뉴 이름이 적혀 있어서 나눠 먹기 편했어요."),
				new Example("맛",0,"제 입맛엔 소스가 조금 많았어요. 다음엔 덜 넣어 달라고 하려고요."),
				new Example(Experience.GOOD,0,"시험 기간 저녁은 여기서 해결했어요."),
				new Example("음식량",0,"운동하고 먹으니 하나로는 살짝 모자랐어요."),
				delivered(Experience.GOOD,0,"밥이 흐트러질까 봐 걱정했는데 포장이 단단해서 잘 도착했어요."),
				new Example("소음",0,"점심엔 주문 부르는 소리가 자주 들려서 조용히 먹고 싶으면 한 시 이후가 나을 듯해요."),
				new Example(Experience.GOOD,0,"처음이라 메뉴 앞에서 한참 고민했는데 인기 있는 조합을 알려주셔서 금방 골랐어요. 다음에는 치즈도 넣어 보려고요."),
				new Example("가격",0,"토핑 두 개에 음료까지 더하니 생각한 예산을 조금 넘겼어요."),
				new Example(Experience.GOOD,0,"야근 전에 든든하게 먹었습니다."),
				new Example("웨이팅",1,"친구랑 수업 끝나자마자 갔는데 15분 정도 기다렸어요. 다음 강의가 바로 있으면 조금 빠듯할 것 같아요."),
				delivered(Experience.GOOD,0,"배달로 받아서 반은 바로 먹고 나머지는 조금 뒤에 먹었는데 밥이 딱딱해지지 않아서 좋았어요."),
				new Example(Experience.GOOD,0,"혼밥하기 편해요."));
			case "N2058128005": return List.of(
				new Example(Experience.GOOD,0,"둘이서 떡볶이에 사리 하나 추가했어요. 처음엔 양이 많아 보였는데 끓이면서 먹다 보니 금방 비웠네요. 마지막에 남은 양념이 특히 맛있었어요."),
				new Example("맛",0,"달달한 떡볶이를 좋아하는 저한테는 살짝 매웠어요."),
				new Example(Experience.GOOD,0,"떡에 양념이 잘 배어 있었어요!"),
				new Example("소음",1,"옆에 단체 손님이 있어서 친구랑 얘기할 때 목소리를 좀 높여야 했어요. 식사만 하기엔 괜찮았어요."),
				delivered("음식 식음",0,"받았을 때 살짝 식어서 집에서 한 번 더 데워 먹었어요."),
				new Example(Experience.GOOD,0,"비 오는 날 생각나는 맛이에요."),
				new Example("좌석",0,"겨울 외투 두 벌 놓으니까 둘이 앉기 조금 좁았어요."));
			case "N1951067437": return List.of(
				new Example(Experience.GOOD,0,"부모님이 학교 근처에 오셔서 같이 갔어요. 국물이 담백해서 소금은 각자 취향대로 넣어 먹었고 닭도 부드러워서 두 분 다 잘 드셨어요."),
				new Example(Experience.GOOD,0,"뜨끈하게 한 그릇 잘 먹었습니다."));
			default: return List.of();
		}
	}

	private static final List<Example> delivery = List.of(
		delivered(Experience.GOOD,0,"문 앞에 두고 벨은 누르지 말아 달라고 했는데 요청대로 왔어요."),
		delivered("최소 주문 금액",0,"혼자 먹기엔 주문 금액을 맞추기가 조금 애매해요."),
		delivered(Experience.GOOD,0,"둘이 다른 메뉴를 주문했는데 구분하기 쉽게 왔어요."),
		delivered("배달 지연",1,"예상보다 15분 늦어서 점심시간에 좀 급하게 먹었어요."),
		delivered(Experience.GOOD,0,"집에서 먹어도 든든하네요."),
		delivered(Experience.GOOD,0,"일회용품 빼 달라는 요청까지 잘 챙겨 주셨어요."),
		delivered(Experience.GOOD,0,"회의 끝나고 먹으려고 주문했는데 딱 맞춰 도착했어요."));

	static List<Experience> create(RestaurantList list, VoteFile votes) {
		List<Experience> samples = new ArrayList<>();
		for (Restaurant r : list.getAll()) {
			String id = r.getId();
			Random random = new Random(id.hashCode());
			List<Example> pool = new ArrayList<>(stories(id));
			boolean featured = !pool.isEmpty();
			int written = pool.size();
			if (!featured) {
				pool.addAll(examples);
				pool.addAll(delivery);
				Collections.shuffle(pool, random);
				int range = random.nextInt(10);
				if (range == 0) written = 0;
				else if (range <= 3) written = 1 + random.nextInt(3);
				else if (range <= 7) written = 5 + random.nextInt(5);
				else written = 12 + random.nextInt(5);
			}
			// 선택만 남긴 응답도 포함한다. 자유 후기 건수와 설문 응답 수는 다르다.
			int count = written + (featured ? written/3 : random.nextInt(4));
			for (int i = 0; i < count; i++) {
				Example e = i < pool.size() ? pool.get(i) : examples.get(random.nextInt(examples.size()));
				Map<String,String> levels = e.answer().equals(Experience.GOOD) ? Map.of()
						: Map.of(e.answer(), ComplaintLevels.of(e.mode(),e.answer())[e.level()]);
				samples.add(new Experience("sample-"+id+"-"+i, id, e.mode(),
						LocalDate.of(2026,12,12).minusDays(i*3 + random.nextInt(3)),
						List.of(e.answer()), levels, i < written ? e.text() : ""));
			}
			for (String item : r.itemCounts().keySet()) {
				Random poll = new Random((id+"|"+item).hashCode());
				if (poll.nextInt(8) == 0) continue;
				votes.get(id,item).setOthers(poll.nextInt(6),poll.nextInt(7),poll.nextInt(5));
			}
		}
		return samples;
	}

	private static final class Example {
		private final String answer;
		private final int level;
		private final String text;
		private final UseMode mode;

		Example(String answer, int level, String text, UseMode mode) {
			this.answer = answer;
			this.level = level;
			this.text = text;
			this.mode = mode;
		}

		Example(String answer, int level, String text) {
			this(answer, level, text, UseMode.VISIT);
		}

		public String answer() { return answer; }
		public int level() { return level; }
		public String text() { return text; }
		public UseMode mode() { return mode; }

		// 같은 내용을 담은 두 객체는 같은 값으로 취급한다.
		@Override public boolean equals(Object obj) {
			if (!(obj instanceof Example)) return false;
			Example other = (Example) obj;
			return Objects.equals(answer, other.answer)
					&& level == other.level
					&& Objects.equals(text, other.text)
					&& mode == other.mode;
		}

		@Override public int hashCode() {
			int hash = Objects.hashCode(answer);
			hash = 31 * hash + level;
			hash = 31 * hash + Objects.hashCode(text);
			hash = 31 * hash + Objects.hashCode(mode);
			return hash;
		}

		@Override public String toString() {
			return "Example[answer=" + answer + ", level=" + level + ", text=" + text + ", mode=" + mode + "]";
		}
	}
}
