import java.util.LinkedHashMap;
import java.util.Map;

// 리뷰 2단계에서 고르는 '얼마나 불편했는지' 선택지. 불편 항목마다 세 개씩, 가벼운 것부터 적는다
class ComplaintLevels {
	private static final Map<String, String[]> LEVELS = new LinkedHashMap<>();
	static {
		LEVELS.put("웨이팅", new String[] {"10분 이내", "10~30분", "30분 넘게"});
		LEVELS.put("좌석", new String[] {"조금 좁았어요", "많이 좁았어요", "자리가 없었어요"});
		LEVELS.put("소음", new String[] {"조금 시끄러웠어요", "대화가 힘들었어요", "매우 시끄러웠어요"});
		LEVELS.put("위치", new String[] {"조금 헤맸어요", "찾기 어려웠어요", "결국 못 찾을 뻔했어요"});
		LEVELS.put("영업", new String[] {"안내와 시간이 달랐어요", "재료가 일찍 떨어졌어요", "문이 닫혀 있었어요"});
		LEVELS.put("가격", new String[] {"조금 비싸요", "많이 비싸요", "예전보다 올랐어요"});
		LEVELS.put("음식량", new String[] {"조금 적었어요", "많이 적었어요", "사진보다 적었어요"});
		LEVELS.put("맛", new String[] {"조금 아쉬웠어요", "많이 아쉬웠어요", "예전보다 못해요"});
		LEVELS.put("위생", new String[] {"조금 신경 쓰였어요", "많이 아쉬웠어요", "다시 가기 어려워요"});
		LEVELS.put("서비스", new String[] {"조금 무뚝뚝했어요", "많이 불친절했어요", "주문 실수가 있었어요"});
		LEVELS.put("배달 지연", new String[] {"10~20분 늦음", "20~40분 늦음", "40분 넘게 늦음"});
		LEVELS.put("음식 식음", new String[] {"조금 식었어요", "많이 식었어요", "눅눅해졌어요"});
		LEVELS.put("포장 불량", new String[] {"조금 샜어요", "많이 샜어요", "용기가 망가졌어요"});
		LEVELS.put("최소 주문 금액", new String[] {"조금 높아요", "혼자 시키기 어려워요", "너무 높아요"});
	}

	// 항목의 선택지 세 개 (없는 항목이면 빈 배열)
	static String[] of(String item) {
		return LEVELS.getOrDefault(item, new String[0]);
	}

	// 이 항목의 선택지 중 하나인가
	static boolean isValid(String item, String level) {
		for (String s : of(item))
			if (s.equals(level)) return true;
		return false;
	}
}
