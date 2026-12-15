import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 성장 규칙: 내 전손시 리뷰 기록만 보고 경험치, 정령 단계, 불 켜진 가게를 계산한다.
// 점수를 따로 쌓아 두지 않고 기록에서 매번 다시 계산하므로, 재시작해도 결과가 같다.
//  - 유효 제출 하나 = 경험치 10 (어떤 답이든, 글이 없어도 같다). '요즘은 어때요?' 투표는 경험치가 없다
//  - 한 가게에는 하루에 한 번만 제출할 수 있다 (방문·배달 합쳐서, 서울 날짜 기준)
//  - 가게 불: 방문 1번 또는 그 가게 배달 2번이면 켜진다. 이미 켜진 가게는 다시 가도 수가 늘지 않는다
class ProgressService {
	static final int DELIVERY_TO_LIGHT = 2;
	static final int XP_PER_REVIEW = 10;

	private final List<Experience> mine;
	private final int xp;
	private final Set<String> lit = new LinkedHashSet<>();              // 불 켜진 가게 ID (켜진 순서)
	private final Map<String, Integer> deliveries = new HashMap<>();   // 가게별 배달 횟수

	ProgressService(List<Experience> mine) {
		this(mine, mine.size() * XP_PER_REVIEW);
	}

	// 시연에서는 점등한 가게 수와 정령 경험치를 따로 설정할 수 있다.
	ProgressService(List<Experience> mine, int xp) {
		this.xp = xp;
		this.mine = mine;
		for (Experience e : mine) {
			String id = e.getShopId();
			if (e.getMode() == UseMode.VISIT) lit.add(id);
			else {
				int count = deliveries.getOrDefault(id, 0) + 1;
				deliveries.put(id, count);
				if (count >= DELIVERY_TO_LIGHT) lit.add(id);
			}
		}
	}

	int getReviewCount() { return mine.size(); }

	int getXp() { return xp; }

	SpiritStage getStage() { return SpiritStage.of(getXp()); }

	// 다음 정령 단계까지 남은 경험치 (마지막 단계면 0)
	int toNextStage() {
		SpiritStage next = getStage().next();
		return next == null ? 0 : next.getNeed() - getXp();
	}

	boolean isLit(String shopId) { return lit.contains(shopId); }

	int getLitCount() { return lit.size(); }

	Set<String> getLitShops() { return lit; }

	// 아직 불이 안 켜진 가게의 배달 횟수 (0 또는 1)
	int deliveryCount(String shopId) {
		return deliveries.getOrDefault(shopId, 0);
	}

	// 오늘 이 가게에 이미 남겼는가
	boolean submittedOn(String shopId, LocalDate date) {
		for (Experience e : mine)
			if (e.getShopId().equals(shopId) && e.getDate().equals(date)) return true;
		return false;
	}

	boolean hasId(String id) {
		for (Experience e : mine)
			if (e.getId().equals(id)) return true;
		return false;
	}

	// 제출할 수 없는 이유. 낼 수 있으면 null
	String blockReason(String shopId, LocalDate date) {
		if (submittedOn(shopId, date)) return "오늘 이 가게는 이미 남겼어요. 내일 다시 남길 수 있어요";
		return null;
	}

	// 이 제출을 더하면 무엇이 바뀌는지 미리 계산한다 (저장 전에 화면 연출을 정하는 데 쓴다)
	Change preview(Experience e) {
		List<Experience> after = new java.util.ArrayList<>(mine);
		after.add(e);
		return new Change(this, new ProgressService(after, xp + XP_PER_REVIEW), e.getShopId());
	}

	// 제출 하나로 생긴 변화
	static class Change {
		final boolean newlyLit;             // 이번에 가게 불이 새로 켜졌는가
		final int deliveryProgress;         // 불이 안 켜졌다면 배달 몇 번째인지 (방문이거나 켜졌으면 0)
		final SpiritStage stageBefore, stageAfter;
		final MapMilestone milestone;       // 이번에 새로 닿은 지도 이정표 (없으면 null)
		final int xpAfter, litAfter;

		Change(ProgressService before, ProgressService after, String shopId) {
			newlyLit = !before.isLit(shopId) && after.isLit(shopId);
			deliveryProgress = after.isLit(shopId) ? 0 : after.deliveryCount(shopId);
			stageBefore = before.getStage();
			stageAfter = after.getStage();
			milestone = MapMilestone.crossed(before.getLitCount(), after.getLitCount());
			xpAfter = after.getXp();
			litAfter = after.getLitCount();
		}

		boolean stageUp() { return stageBefore != stageAfter; }
	}
}
