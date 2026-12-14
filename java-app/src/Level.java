import java.awt.*;

// 주변 식당과 비교한 결과 세 단계 (글자색, 연한 배경색)
// 많음은 빨강, 비슷함은 경계라서 노랑, 적음은 좋은 쪽이라 초록으로 긍정적으로 보여 준다
enum Level {
	MORE("▲ 주변보다 불만 많음", new Color(240, 40, 50), new Color(255, 234, 235)),
	SAME("＝ 주변과 비슷", new Color(236, 130, 0), new Color(255, 243, 214)),
	LESS("▼ 주변보다 불만 적음", new Color(0, 168, 84), new Color(220, 248, 232));

	private final String text;
	private final Color color;
	private final Color soft;

	Level(String text, Color color, Color soft) {
		this.text = text;
		this.color = color;
		this.soft = soft;
	}

	String getText() { return text; }
	Color getColor() { return color; }
	Color getSoft() { return soft; }

	// 이 식당 비율과 주변 평균을 비교한다. 3%p(Weakness.GAP) 이상 차이 나야 많음/적음
	static Level compare(int rate, int avg) {
		if (rate - avg >= Weakness.GAP) return MORE;
		if (avg - rate >= Weakness.GAP) return LESS;
		return SAME;
	}
}
