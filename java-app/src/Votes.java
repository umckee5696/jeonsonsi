// "요즘은 어때요?" 숫자: 지금도 그래요 / 저는 좋았어요 / 최근에 나아졌어요 세 개와 내가 고른 버튼
class Votes {
	private int[] count = new int[3];
	private int chosen = -1;   // -1이면 아직 안 고름

	int getCount(int i) { return count[i]; }
	int getChosen() { return chosen; }

	int getTotal() {
		return count[0] + count[1] + count[2];
	}

	// 파일에서 읽은 숫자로 채운다
	void set(int now, int good, int better, int chosen) {
		count[0] = now;
		count[1] = good;
		count[2] = better;
		this.chosen = chosen;
	}

	// 버튼을 누르면 그 숫자가 1 오른다. 다른 버튼을 고른 적이 있으면 그쪽에서 1 빼고 옮긴다.
	// 같은 버튼을 다시 누르면 아무것도 바꾸지 않고 false를 돌려준다
	boolean choose(int i) {
		if (chosen == i) return false;
		if (chosen >= 0) count[chosen]--;
		count[i]++;
		chosen = i;
		return true;
	}
}
