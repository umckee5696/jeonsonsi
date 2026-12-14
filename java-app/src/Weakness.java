import java.util.ArrayList;

// 단점 항목 하나: 이 항목을 언급한 리뷰, 요약 문장, 사장님 한마디, 주변 평균, 요즘 상태 숫자
class Weakness {
	static final int GAP = 3;   // 주변 평균과 3%p 이상 차이 나면 많음/적음

	private String name;
	private String summary;
	private String comment;
	private int analyzed;                                  // 이 탭에서 분석한 리뷰 수
	private int avg;                                       // 주변 평균 (RestaurantList가 계산해서 넣어 준다)
	private ArrayList<Quote> quotes = new ArrayList<>();   // 이 불편을 언급한 리뷰 (최신순)
	private Votes votes = new Votes();

	Weakness(String name, String summary, String comment, int analyzed) {
		this.name = name;
		this.summary = summary;
		this.comment = comment;
		this.analyzed = analyzed;
	}

	String getName() { return name; }
	String getComment() { return comment; }
	ArrayList<Quote> getQuotes() { return quotes; }
	int getAvg() { return avg; }
	Votes getVotes() { return votes; }

	void setAvg(int avg) {
		this.avg = avg;
	}

	// 같은 달이면 먼저 넣은 리뷰가 앞에 오도록, 최신 달부터 끼워 넣는다
	void addQuote(Quote q) {
		int i = 0;
		while (i < quotes.size() && quotes.get(i).getMonth().compareTo(q.getMonth()) >= 0)
			i++;
		quotes.add(i, q);
	}

	// 언급 비율(%) = 이 불편을 언급한 리뷰 수 ÷ 분석한 리뷰 수
	double getExactRate() {
		return quotes.size() * 100.0 / analyzed;
	}

	// 화면에 보여 주는 정수 비율. 비교도 화면에 보이는 숫자끼리 한다
	int getRate() {
		return (int) Math.round(getExactRate());
	}

	// 이 식당 비율 - 주변 평균
	int getDiff() {
		return getRate() - avg;
	}

	Level getLevel() {
		return Level.compare(getRate(), avg);
	}

	// 요약 문장은 비교 결과에 맞춰 표현을 바꾼다 (실제보다 부풀리지 않도록)
	String getHeadline() {
		if (summary == null) return getRate() == 0 ? "언급한 리뷰가 없어요" : "언급이 조금 있었어요";
		Level l = getLevel();
		if (l == Level.MORE) return summary + "는 말이 주변보다 많았어요";
		if (l == Level.LESS) return summary + "는 말이 주변보다 적었어요";
		return summary + "는 말이 일부 있었어요";
	}

	// 배지에 쓰는 불만 내용: "좌석 적음"처럼 뜻이 헷갈리지 않게 어떤 불만인지 적는다
	String getComplaint() {
		switch (name) {
			case "웨이팅": return "긴 웨이팅";
			case "좌석": return "좁은 좌석";
			case "소음": return "소음 불편";
			case "위치": return "찾기 힘든 위치";
			case "영업": return "영업시간 불편";
			case "배달 지연": return "늦은 배달";
			case "음식 식음": return "식은 음식";
			case "포장 불량": return "포장 불량";
			case "최소 주문 금액": return "높은 최소 주문 금액";
			case "가격": return "비싼 가격";
			case "음식량": return "적은 음식량";
			case "맛": return "맛 불만";
			case "위생": return "위생 불량";
			case "서비스": return "불친절";
			default: return name + " 불만";
		}
	}
}
