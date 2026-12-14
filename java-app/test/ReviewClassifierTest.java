import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

class ReviewClassifierTest {
	private static int checks;
	private static void check(boolean ok, String name) {
		if (!ok) throw new AssertionError(name);
		checks++;
	}

	private static void expect(String text, String... expected) {
		var marks = ReviewClassifier.classify(text);
		check(marks.keySet().equals(Set.of(expected)),text+" → "+marks);
		for (String excerpt : marks.values())
			check(!excerpt.isBlank() && text.contains(excerpt),"원문과 다른 구절");
	}

	public static void main(String[] args) throws Exception {
		for (String text : List.of("다 좋았어요", "서비스로 만두 주셨어요", "웨이팅 15분 했어요", "웨이팅 없이 입장",
				"매운 건 1,000원 비싸요", "비싸지만 그만한 값 해요", "비싼가 했는데 푸짐해서 만족",
				"처음엔 싱거웠는데 지금은 맛있어요", "질기다는 편견이 사라졌어요", "다른 집은 더러운데 여긴 깨끗해요",
				"사진 못 찍어서 아쉽네요", "눅눅해지기 전에 드세요", "전혀 비싸지 않아요", "하나도 안 짜요",
				"불친절하다는 리뷰 봤는데 친절했어요", "너무 맛있어서 양이 부족하게 느껴져요", "양이 적다는 분도 있는데",
				"오래 기다리지 않았어요", "잡내가 전혀 없었어요", "직원분도 친절하고 너무 시원했어요")) expect(text);
		expect("맛있는데 양이 좀 적어요","음식량");
		expect("가격이 비싸요. 맛있어요.","가격");
		expect("가격대비별루에요","가격");
		expect("너무 오래 기다렸어요","웨이팅");
		expect("맛있지만 불친절해요","서비스");
		expect("서비스로 음료 받았는데 맛이 별로예요","맛");
		expect("테 이 블 이 끈 적 거 려 요","위생");
		expect("좌석이 좁고 시끄러워요","좌석","소음");
		expect("배달이 늦었어요. 포장이 터졌어요","배달 지연","포장");
		expect("양이 좀 적고, 직원분이 반말하셔서 기분 상했어요","음식량","서비스");
		expect("맛있어요 ".repeat(30)+"가격이 비싸요","가격");
		check("양이 좀 적어요".equals(ReviewClassifier.classify("맛있는데 양이 좀 적어요").get("음식량")),"절별 형광펜");
		testContext();
		testInput();
		System.out.println("후기 분류·원문·집계 "+checks+"개 통과");
	}

	private static void testContext() {
		for (String text : List.of(
				"보통 불친절한데 여긴 웃으며 맞아주세요", "성신여대 매장은 더럽고 냄새나는데 한성대점은 쾌적해요",
				"가끔 지저분한 집도 있는데 여기는 깨끗했어요", "불친절하단 얘기 듣고 걱정했어요",
				"비싸지만 비싼 값은 해요", "비싸지만 그 값을 해요", "비싸지만 돈이 아깝지 않아요",
				"가격은 좀 부담돼도 안심하고 먹어요", "맛없는 메뉴가 없는 게 단점이에요",
				"살짝 짜서 밥 더 넣으니 간 딱 맞고 좋았어요", "맛이 아쉽지만 괜찮아요",
				"좌석은 협소한 편입니다", "협소하긴 한데 그 맛에 가는 거죠",
				"대기 시간은 좀 길었는데 앱으로 예약하면 편해요", "대기가 길어요", "주말엔 웨이팅이 있어요"))
			expect(text);
		expect("비싸지만 맛있어요","가격");
		expect("비싸지만 생각보다 맛있어요","가격");
		expect("비싸지만 그만한 가치가 없어요","가격");
		expect("비싸지만 그만한 가치가 있어요");
		expect("비싸지만 그 값을 해요. 직원은 불친절했어요","서비스");
		expect("비싸지만 그 값을 못해요","가격");
		expect("비싸지만 그 정도로 맛있진 않아요","가격");
		expect("비싸지만 그만한 값 해요. 양은 적어요","음식량");
		expect("홀은 좁고 덥지만 맛집","좌석");
		expect("좌석은 협소한 편이라 불편했어요","좌석");
		expect("대기가 너무 길었어요","웨이팅");
		expect("웨이팅 20분 했어요ㅠㅠ","웨이팅");
		expect("직원이 불친절했지만 음식 맛은 좋았어요","서비스");
		expect("다른 가게는 깨끗한데 여기는 테이블이 끈적거려요","위생");
	}

	private static void testInput() throws Exception {
		Path dir = Files.createTempDirectory("review-test");
		Path shops = dir.resolve("shops.txt"), raw = dir.resolve("raw.tsv");
		try {
			Files.writeString(shops,"식당|A|식당|분식|100|-|-|1|2|Z1\n분석|1\n리뷰|old|2026-01-01|통합|0|짜요|맛=짜요\n");
			ReviewFile source = new ReviewFile(shops.toFile());
			check(source.readWithRaw(raw.toFile()).find("A").countOf("맛")==1,"원문 없을 때 기존 자료");
			List<String> lines = new ArrayList<>();
			for (int i=0;i<=300;i++) {
				String text = switch (i) {
					case 0 -> "짜요";
					case 299 -> "";
					case 300 -> "가격이 비싸요. 가격이 비싸요. 양이 적어요";
					default -> "좋아요";
				};
				lines.add("A\t"+i+"\t"+LocalDate.of(2025,1,1).plusDays(i)+"\t0\t"+text);
			}
			lines.add(lines.get(300));
			Files.write(raw,lines);
			Restaurant shop = source.readWithRaw(raw.toFile()).find("A");
			check(shop.getAnalyzed()==299,"중복 제거 후 최신 300개 중 빈 본문 제외");
			check(shop.getMentionedCount()==1 && shop.countOf("맛")==0,"이전 결과 혼합 금지");
			check(shop.countOf("가격")==1 && shop.countOf("음식량")==1,"복수 항목별 집계");
			check("양이 적어요".equals(shop.quotesFor("음식량").get(0).getHighlight()),"상세 화면 형광펜 연결");
		} finally {
			Files.deleteIfExists(raw);
			Files.deleteIfExists(shops);
			Files.deleteIfExists(dir);
		}
	}
}
