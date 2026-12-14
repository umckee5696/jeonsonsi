// 정령의 성장 단계: 경험치로 정해진다 (전손시 리뷰 한 번에 경험치 10).
// 앞 단계는 빨리 자라서 처음 쓰는 주에 바로 변화를 보고, 뒤로 갈수록 간격이 벌어진다.
enum SpiritStage {
	CANDLE(0, "촛불", "spirit_1_candle.png", "작은 불씨가 등굣길을 밝혀요"),
	LANTERN(20, "등불", "spirit_2_lantern.png", "작은 등불들이 길 위로 떠올라요"),
	STAR(50, "별빛", "spirit_3_star.png", "별빛이 꼬리를 그리며 내려와요"),
	MOON(100, "달빛", "spirit_4_moon.png", "초승달과 별무리가 거리를 밝혀요"),
	SUN(200, "햇빛", "spirit_5_sun_base.png", "역에 도착하면 햇살이 펼쳐져요"),
	SUN_WAVE(350, "한낮 햇빛", "spirit_5_sun.png", "정령을 감싼 금빛 햇살이 역에서 활짝 펼쳐져요"),
	GALAXY(500, "은하", "spirit_6_galaxy_base.png", "작은 나선은하가 정령을 감싸며 돌아요"),
	GALAXY_GLOW(1000, "빛나는 은하", "spirit_6_galaxy.png", "별자리가 이어지고 밝은 나선은하가 정령을 감싸요");

	private final int need;        // 이 단계가 되는 누적 경험치
	private final String title;
	private final String image;    // icons/spirit 폴더의 그림
	private final String effect;   // 불을 켤 때의 모습 설명

	SpiritStage(int need, String title, String image, String effect) {
		this.need = need;
		this.title = title;
		this.image = image;
		this.effect = effect;
	}

	int getNeed() { return need; }
	String getTitle() { return title; }
	String getImage() { return image; }
	String getEffect() { return effect; }

	// 누적 경험치에 맞는 단계
	static SpiritStage of(int xp) {
		SpiritStage s = CANDLE;
		for (SpiritStage st : values())
			if (xp >= st.need) s = st;
		return s;
	}

	// 다음 단계 (마지막이면 null)
	SpiritStage next() {
		return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
	}
}
