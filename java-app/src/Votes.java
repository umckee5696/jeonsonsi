// 불편 항목 하나의 "요즘은 어때요?" 숫자: 지금도 그래요 / 저는 좋았어요 / 최근에 나아졌어요.
// 다른 손님 숫자(샘플)와 내 선택을 따로 갖고, 화면에는 둘을 합쳐 보여 준다. 경험치와는 상관없다
class Votes {
	static final String[] LABELS = {"지금도 그래요", "저는 좋았어요", "최근에 나아졌어요"};

	private final int[] others = new int[3];
	private int chosen = -1;   // 내 선택 (-1이면 아직 안 고름)

	int getChosen() { return chosen; }

	int getCount(int i) {
		return others[i] + (chosen == i ? 1 : 0);
	}

	int getTotal() {
		return getCount(0) + getCount(1) + getCount(2);
	}

	void setOthers(int now, int good, int better) {
		others[0] = now;
		others[1] = good;
		others[2] = better;
	}

	void setChosen(int i) {
		chosen = i;
	}

	// 버튼을 누르면 내 선택이 바뀐다. 같은 버튼을 다시 누르면 선택을 취소한다.
	boolean choose(int i) {
		if (i < 0 || i >= others.length) return false;
		chosen = chosen == i ? -1 : i;
		return true;
	}
}
