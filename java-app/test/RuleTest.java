import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// 성장 규칙과 집계 자동 검증. test.command(맥) 또는 test.bat(윈도우)로 실행한다.
// 화면 없이 규칙 클래스만 검사하므로 몇 초 안에 끝난다. 하나라도 틀리면 종료 코드 1
public class RuleTest {
	private static int pass, fail;
	private static final LocalDate D = LocalDate.of(2026, 12, 1);

	public static void main(String[] args) throws Exception {
		File dir = Files.createTempDirectory("jeonsonsi-test").toFile();
		RestaurantList list = sampleList(dir);

		ShopVoices ranked = new ShopVoices("A", List.of(
				exp("A",UseMode.VISIT,D,"맛"),exp("A",UseMode.VISIT,D,"좌석"),
				exp("A",UseMode.VISIT,D.plusDays(2),"가격"),exp("A",UseMode.VISIT,D.plusDays(1),"좌석")));
		check("정령 후기 빈도 우선, 동률은 최신순",List.copyOf(ranked.getItemCounts().keySet()).equals(List.of("좌석","가격","맛")));
		Restaurant external = new Restaurant("X","테스트","한식",0,null,new String[0],0,0,"Z1");
		for (int i : new int[]{0,2,1,3}) {
			ExternalReview review = new ExternalReview("r"+i,D.plusDays(i).toString(),"방문",0,"글");
			review.addMark(new String[]{"맛","좌석","좌석","가격"}[i],"글");
			external.addReview(review);
		}
		check("외부 후기 빈도 우선, 동률은 최신순",List.copyOf(external.itemCounts().keySet()).equals(List.of("좌석","가격","맛")));
		javax.swing.SwingUtilities.invokeAndWait(() -> {
			for (SpiritStage stage : SpiritStage.values()) {
				var heading = SpiritScreen.stageHeading(stage);
				var level = (javax.swing.JLabel)heading.getComponent(0);
				var name = (javax.swing.JLabel)heading.getComponent(1);
				boolean aligned = level.getText().equals("Lv." + (stage.ordinal()+1))
						&& name.getText().equals(stage.getTitle()+" 정령");
				boolean fits = true;
				// 창 너비 360, 353, 340px에서 정령 그림과 여백을 제외한 제목 폭, 이후 다시 확대
				for (int width : new int[]{184,177,164,260}) {
					heading.setSize(width,heading.getPreferredSize().height);
					heading.doLayout();
					aligned &= level.getX()==0 && name.getX()+name.getWidth()==width;
					fits &= level.getWidth()+5 <= name.getX()
							&& level.getWidth() >= level.getPreferredSize().width
							&& name.getWidth() >= name.getPreferredSize().width;
				}
				check(stage.getTitle()+" 레벨 왼쪽 및 이름 오른쪽 정렬",aligned);
				check(stage.getTitle()+" 이름 전체 표시 및 크기 복원",fits
						&& level.getFont().getSize()==21 && name.getFont().getSize()==21);
			}
			var panel = new javax.swing.JPanel();
			ReviewTopics.addTo(panel, Map.of("맛",1,"가격",1), (k,n)->new javax.swing.JLabel(k));
			check("두 항목은 버튼 생략",panel.getComponentCount()==3);
			panel.removeAll();
			ReviewTopics.addTo(panel,ranked.getItemCounts(),(k,n)->new javax.swing.JLabel(k));
			var button = (javax.swing.JButton)panel.getComponent(panel.getComponentCount()-1);
			var extra = panel.getComponent(3);
			check("나머지 항목 기본 숨김",!extra.isVisible());
			button.doClick(0);
			check("나머지 항목 펼치기",extra.isVisible() && panel.getComponent(panel.getComponentCount()-1)==button);
			button.doClick(0);
			check("나머지 항목 접기",!extra.isVisible());
		});

		for (String key : UseMode.DELIVERY.getItems()) {
			String[] options = ComplaintLevels.of(UseMode.DELIVERY,key);
			check("배달 질문 및 선택지 "+key, ComplaintLevels.deliveryQuestion(key).endsWith("?")
					&& options.length==(key.equals("배달 지연") ? 4 : 3) && java.util.Arrays.stream(options).noneMatch(t -> t.contains("다시 가기")));
		}
		Experience deliveryHygiene = new Experience("h1","A",UseMode.DELIVERY,D,List.of("위생"),Map.of("위생","다시 가기 어려워요"),"");
		Experience visitHygiene = new Experience("h2","A",UseMode.VISIT,D,List.of("위생"),Map.of("위생","다시 가기 어려워요"),"");
		var hygiene = new ShopVoices("A",List.of(deliveryHygiene,visitHygiene)).levelsOf("위생");
		check("과거 위생 응답 구분", deliveryHygiene.hasAllLevels() && visitHygiene.hasAllLevels()
				&& deliveryHygiene.answerText().contains("다시 주문") && visitHygiene.answerText().contains("다시 가기")
				&& hygiene.size()==4 && hygiene.get("다시 주문하기가 망설여져요")==1 && hygiene.get("다시 가기 어려워요")==1);
		check("과거 배달 지연 응답",new Experience("late","A",UseMode.DELIVERY,D,List.of("배달 지연"),
				Map.of("배달 지연","20~40분 늦음"),"").hasAllLevels());
		testDistributions();

		// 1. 첫 방문: 경험치 10, 불 켜짐
		AppState s = newState(list, new File(dir, "t1.txt"));
		ProgressService.Change c = s.submit(exp("A", UseMode.VISIT, D, Experience.GOOD));
		check("첫 방문 경험치 10", s.progress().getXp() == 10);
		check("첫 방문 불 켜짐", c.newlyLit && s.progress().isLit("A"));

		// 2. 다른 날 재방문: 경험치는 늘고 불 켜진 가게 수는 그대로
		c = s.submit(exp("A", UseMode.VISIT, D.plusDays(1), "웨이팅"));
		check("재방문 경험치 20", s.progress().getXp() == 20);
		check("재방문은 점등 수 그대로", s.progress().getLitCount() == 1 && !c.newlyLit);

		// 3. 당일 중복: 같은 가게 같은 날 두 번째 제출은 막는다 (방문·배달 합쳐서)
		check("당일 중복 방문 막기", throwsState(() -> s.submit(exp("A", UseMode.VISIT, D.plusDays(1), "가격"))));
		check("당일 방문 뒤 배달도 막기", throwsState(() -> s.submit(exp("A", UseMode.DELIVERY, D.plusDays(1), "맛"))));
		check("같은 날 다른 가게는 가능", s.submit(exp("B", UseMode.VISIT, D.plusDays(1), Experience.GOOD)).newlyLit);

		// 4. 같은 제출 ID를 두 번 내면 한 번만 저장된다 (연타·재시도)
		Experience once = exp("C", UseMode.VISIT, D.plusDays(5), "소음");
		s.submit(once);
		int xp = s.progress().getXp();
		check("같은 제출 두 번 저장 안 됨", throwsState(() -> s.submit(once)) && s.progress().getXp() == xp);

		// 5. 배달 두 번: 1/2 다음 날 2/2에서 켜진다
		AppState d = newState(list, new File(dir, "t5.txt"));
		c = d.submit(exp("A", UseMode.DELIVERY, D, "배달 지연"));
		check("배달 1회는 1/2", !c.newlyLit && c.deliveryProgress == 1 && d.progress().deliveryCount("A") == 1);
		c = d.submit(exp("A", UseMode.DELIVERY, D.plusDays(1), Experience.GOOD));
		check("배달 2회면 점등", c.newlyLit && d.progress().isLit("A"));
		check("배달 2회 경험치 20", d.progress().getXp() == 20);

		// 6. 서로 다른 가게 배달은 합치지 않는다
		AppState e = newState(list, new File(dir, "t6.txt"));
		e.submit(exp("A", UseMode.DELIVERY, D, "맛"));
		e.submit(exp("B", UseMode.DELIVERY, D, "맛"));
		check("다른 가게 배달은 합산 안 함", e.progress().getLitCount() == 0);

		// 7. 배달 1회 뒤 방문하면 바로 켜진다
		c = e.submit(exp("A", UseMode.VISIT, D.plusDays(1), Experience.GOOD));
		check("배달 뒤 방문하면 즉시 점등", c.newlyLit && e.progress().getLitCount() == 1);

		// 8. 답 규칙: '없었어요'·'기억 안 나요'는 다른 답과 함께 못 고른다. 답이 없으면 못 낸다
		check("다 좋았어요 + 항목 거절", throwsArg(() -> new Experience("x", "A", UseMode.VISIT, D, List.of(Experience.GOOD, "웨이팅"), "")));
		check("기억 안 나요 + 다 좋았어요 거절", throwsArg(() -> new Experience("x", "A", UseMode.VISIT, D, List.of(Experience.FORGOT, Experience.GOOD), "")));
		check("빈 답 거절", throwsArg(() -> new Experience("x", "A", UseMode.VISIT, D, List.of(), "")));

		// 8-1. 불편 항목마다 정도를 골라야 저장된다
		AppState lv = newState(list, new File(dir, "t8.txt"));
		check("정도 없이 저장 거절", throwsState(() -> lv.submit(new Experience(Experience.newId(), "A", UseMode.VISIT, D, List.of("웨이팅"), ""))));
		check("없는 정도 거절", throwsState(() -> lv.submit(new Experience(Experience.newId(), "A", UseMode.VISIT, D, List.of("웨이팅"), Map.of("웨이팅", "한 시간"), ""))));
		check("정도 거절 뒤 기록 없음", lv.progress().getXp() == 0);

		// 9. 전손시 통계: 기억 안 나요는 분모에서 빼고, 다 좋았어요는 넣는다. 복수 항목은 각각 센다. 보상은 같다
		AppState v = newState(list, new File(dir, "t9.txt"));
		v.submit(exp("A", UseMode.VISIT, D, Experience.FORGOT));
		v.submit(exp("A", UseMode.VISIT, D.plusDays(1), Experience.GOOD));
		v.submit(new Experience(Experience.newId(), "A", UseMode.VISIT, D.plusDays(2), List.of("웨이팅", "가격"),
				Map.of("웨이팅", "30분 넘게", "가격", "조금 비싸요"), "줄이 길었어요"));
		Experience multi = new Experience("multi","A",UseMode.VISIT,D,List.of("맛","가격"),"두 메뉴를 먹었어요");
		Experience note = new Experience("note","A",UseMode.DELIVERY,D.plusDays(1),List.of(Experience.FORGOT),"포장이 깔끔했어요");
		ShopVoices stories = new ShopVoices("A",List.of(multi,note,
				new Experience("empty","A",UseMode.VISIT,D,List.of(Experience.GOOD),"　"),
				new Experience("other","B",UseMode.VISIT,D,List.of(Experience.GOOD),"다른 가게")));
		check("가게별 자유 후기 최신순 및 복수 항목 중복 제외",stories.getWithText().equals(List.of(note,multi)));
		Experience praise = new Experience("praise","A",UseMode.VISIT,D.plusDays(2),List.of(Experience.GOOD),"좋아요");
		Experience old = new Experience("old","A",UseMode.VISIT,D.minusDays(1),List.of("맛"),"조금 짜요");
		ShopVoices mixed = new ShopVoices("A",List.of(old,note,praise,multi));
		check("전체 최신순",mixed.stories(ShopVoices.Order.LATEST,java.util.Set.of()).equals(List.of(praise,note,multi,old)));
		check("전체 오래된순",mixed.stories(ShopVoices.Order.OLDEST,java.util.Set.of()).equals(List.of(old,multi,note,praise)));
		var keys = java.util.Set.of("맛","가격");
		check("여러 항목 중 하나 이상, 중복 없이",mixed.stories(ShopVoices.Order.LATEST,keys).equals(List.of(multi,old)));
		check("필터 유지와 오래된순",mixed.stories(ShopVoices.Order.OLDEST,keys).equals(List.of(old,multi)));
		check("방문 배달 전체 항목과 빈 항목",mixed.storyCounts().size()==14 && mixed.storyCounts().get("배달 지연")==0);
		check("배달 글만",mixed.stories(ShopVoices.Order.LATEST,java.util.Set.of(),UseMode.DELIVERY).equals(List.of(note)));
		check("방문 항목과 정렬",mixed.stories(ShopVoices.Order.OLDEST,keys,UseMode.VISIT).equals(List.of(old,multi)));
		check("배달 필터 항목별 글 수",mixed.storyCounts(UseMode.DELIVERY).get("맛")==0);
		check("글 건수 순",mixed.storyCounts().keySet().iterator().next().equals("맛") && mixed.storyCounts().get("맛")==2);
		ShopVoices onlyNote = new ShopVoices("A",List.of(note));
		check("기억 안 나요 글은 통계와 별도로 표시",onlyNote.getValid()==0 && onlyNote.getWithText().size()==1);
		ShopVoices sv = v.voicesOf("A");
		check("응답 전체 3건", sv.getTotal() == 3);
		check("유효 응답 2건 (기억 안 나요 제외)", sv.getValid() == 2);
		check("다 좋았어요 1건", sv.getGood() == 1);
		check("정도별 건수", sv.levelsOf("웨이팅").getOrDefault("30분 넘게", 0) == 1);
		check("복수 항목 각각 1건", sv.getItemCounts().get("웨이팅") == 1 && sv.getItemCounts().get("가격") == 1);
		check("어떤 답이든 경험치 같음", v.progress().getXp() == 30);

		// 10. 취소: 제출하지 않으면 아무 기록도 생기지 않는다
		File t10 = new File(dir, "t10.txt");
		AppState cancel = newState(list, t10);
		exp("A", UseMode.VISIT, D, "맛");   // 만들기만 하고 내지 않는다
		check("취소하면 기록 없음", cancel.progress().getXp() == 0 && !t10.exists());

		// 11. 저장 오류: 저장에 실패하면 기록과 성장이 바뀌지 않는다
		File blocker = new File(dir, "blocker");
		Files.writeString(blocker.toPath(), "x");
		AppState broken = newState(list, new File(blocker, "cannot.txt"));   // 부모가 파일이라 저장할 수 없다
		boolean ioFailed = false;
		try { broken.submit(exp("A", UseMode.VISIT, D, "맛")); } catch (java.io.IOException ex) { ioFailed = true; }
		check("저장 오류는 예외", ioFailed);
		check("저장 오류 뒤 기록 그대로", broken.progress().getXp() == 0 && !broken.progress().isLit("A"));

		// 12. 재시작 복원: 같은 파일을 다시 읽으면 같은 결과. 글 속의 | 줄바꿈 \ 한글도 그대로
		File t12 = new File(dir, "t12.txt");
		AppState r1 = newState(list, t12);
		String tricky = "좋았어요|그런데\n줄바꿈 \\ 역슬래시";
		r1.submit(new Experience(Experience.newId(), "A", UseMode.DELIVERY, D, List.of("포장 불량"), Map.of("포장 불량", "조금 샜어요"), tricky));
		r1.submit(exp("B", UseMode.VISIT, D, Experience.GOOD));
		AppState r2 = newState(list, t12);
		check("재시작 뒤 경험치 같음", r2.progress().getXp() == 20);
		check("재시작 뒤 정도 복원", "조금 샜어요".equals(r2.getMine().get(0).getLevels().get("포장 불량")));
		check("예전 표기 '없었어요'는 다 좋았어요", Experience.parse("x", "A", UseMode.VISIT, D, "없었어요", "").isGood());
		check("재시작 뒤 점등 같음", r2.progress().getLitCount() == 1 && r2.progress().deliveryCount("A") == 1);
		check("재시작 뒤 글 복원", r2.getMine().get(0).getText().equals(tricky));

		// 13. 정령 단계 경계 (경험치 기준, 리뷰 한 번에 10)
		int[][] stageCases = {{0, 0}, {10, 0}, {20, 1}, {40, 1}, {50, 2}, {90, 2}, {100, 3}, {190, 3}, {200, 4}, {340, 4}, {350, 5}, {490, 5}, {500, 6}, {990, 6}, {1000, 7}};
		for (int[] sc : stageCases)
			check("경험치 " + sc[0] + " → " + SpiritStage.values()[sc[1]].getTitle(), SpiritStage.of(sc[0]).ordinal() == sc[1]);

		// 14. 지도 이정표 경계
		int[] edges = {5, 10, 15, 20, 25, 40, 80};
		for (int i = 0; i < edges.length; i++) {
			check(edges[i] + "곳 이정표 도달", MapMilestone.crossed(edges[i] - 1, edges[i]) == MapMilestone.values()[i]);
			check((edges[i] - 1) + "곳은 아직", !MapMilestone.values()[i].reached(edges[i] - 1));
		}

		// 15. 정령과 지도는 따로 자란다: 같은 가게를 10일 다니면 정령은 달빛(경험치 100), 불은 1곳
		AppState sep = newState(list, new File(dir, "t15.txt"));
		for (int i = 0; i < 10; i++) sep.submit(exp("A", UseMode.VISIT, D.plusDays(i), Experience.GOOD));
		check("같은 가게 10회: 정령 달빛", sep.progress().getStage() == SpiritStage.MOON);
		check("같은 가게 10회: 점등 1곳, 이정표 없음", sep.progress().getLitCount() == 1 && MapMilestone.nextFor(1) == MapMilestone.STREET_LIGHTS);

		// 16. 외부 리뷰 집계: 한 리뷰가 여러 항목이면 항목마다 1, 전체 불편은 1. 같은 리뷰 ID는 한 번만. 분석 수는 300까지
		Restaurant a = list.find("A");
		check("전체 불편 언급은 리뷰 수 (항목 합 아님)", a.getMentionedCount() == 2);
		check("항목별 건수", a.countOf("웨이팅") == 2 && a.countOf("가격") == 1);
		check("최신순 정렬", a.getReviews().get(0).getDate().equals("2026-11-02"));
		check("분석 수 300 상한", a.getAnalyzed() == 300);
		check("분석 0건 가게", list.find("C").getAnalyzed() == 0 && list.find("C").getMentionRate() < 0);
		AppState checked = new AppState(list, new MapLayout(), List.of(), new VoteFile());
		checked.setRealData(true);
		File noText = new File(dir, "confirmed-no-text.txt");
		checked.loadConfirmedNoText(noText);
		check("수집 결과만 비어 있으면 글 후기 없음으로 확정하지 않음", !checked.hasNoNaverText(list.find("C")));
		Files.writeString(noText.toPath(), "C\nA\n");
		checked.loadConfirmedNoText(noText);
		check("글 후기 없음 확인", checked.hasNoNaverText(list.find("C")));
		check("확인 후 글이 수집되면 분석값 우선", !checked.hasNoNaverText(a));
		checked.setRealData(false);
		check("가상 식당에는 네이버 확인 기록 미적용", !checked.hasNoNaverText(list.find("C")));

		Restaurant few = new Restaurant("D", "소수", "한식", 1, null, new String[0], 0, 0, "Z1");
		few.setAnalyzed(9);
		few.addReview(a.getReviews().get(0));
		Restaurant ten = new Restaurant("E", "경계", "한식", 2, null, new String[0], 0, 0, "Z1");
		ten.setAnalyzed(10);
		Restaurant b = list.find("B"), zero = list.find("C");
		var shops = new ArrayList<>(List.of(zero, few, ten, b, a));
		check("가까운 순", list.sorted(shops, 0).equals(List.of(few, ten, a, b, zero)));
		check("아쉬운 점 적은 순", list.sorted(shops, 1).equals(List.of(ten, b, a, few, zero)));
		check("네이버 아쉬운 점 많은 순", list.sorted(shops, 2).equals(List.of(a, ten, b, few, zero)));
		check("리뷰 많은 순", list.sorted(shops, 3).equals(List.of(a, b, ten, few, zero)));
		var guests = Map.of(a, sv, b, new ShopVoices("B", List.of(exp("B", UseMode.VISIT, D, Experience.GOOD))),
				zero, new ShopVoices("C", List.of()));
		var subset = new ArrayList<>(List.of(zero, b, a));
		check("손님 아쉬운 점 적은 순", list.sorted(subset, 4, guests).equals(List.of(b, a, zero)));
		check("손님 아쉬운 점 많은 순", list.sorted(subset, 5, guests).equals(List.of(a, b, zero)));
		check("손님 후기 많은 순", list.sorted(subset, 6, guests).equals(List.of(a, b, zero)));

		// 16-1. 요즘은 어때요? 투표: 경험치 없음, 다시 누르면 선택이 바뀌고, 재시작해도 남는다
		File myVotes = new File(dir, "votes.txt");
		VoteFile vf = new VoteFile();
		AppState vs = new AppState(list, new MapLayout(), new ArrayList<>(), new ExperienceFile(new File(dir, "t16.txt")), vf, myVotes);
		vs.votesOf("A", "웨이팅").setOthers(3, 2, 1);
		check("투표하면 숫자 +1", vs.chooseVote("A", "웨이팅", 2) && vs.votesOf("A", "웨이팅").getCount(2) == 2);
		check("같은 버튼 다시 누르면 내 투표만 취소", vs.chooseVote("A", "웨이팅", 2)
				&& vs.votesOf("A", "웨이팅").getTotal() == 6 && vs.votesOf("A", "웨이팅").getChosen() == -1);
		VoteFile canceled = new VoteFile();
		canceled.loadMine(myVotes);
		check("재시작 후에도 취소 유지", canceled.get("A", "웨이팅").getChosen() == -1);
		vs.chooseVote("A", "맛", 0);
		vs.chooseVote("A", "맛", 0);
		check("마지막 한 표 취소", vs.votesOf("A", "맛").getTotal() == 0);
		vs.chooseVote("A", "웨이팅", 2);
		vs.chooseVote("A", "웨이팅", 0);
		check("다른 버튼으로 옮기기", vs.votesOf("A", "웨이팅").getCount(0) == 4 && vs.votesOf("A", "웨이팅").getCount(2) == 1);
		check("투표는 경험치 없음", vs.progress().getXp() == 0);
		VoteFile vf2 = new VoteFile();
		AppState vs2 = new AppState(list, new MapLayout(), new ArrayList<>(), new ExperienceFile(new File(dir, "t16.txt")), vf2, myVotes);
		check("재시작 뒤 내 투표 복원", vs2.votesOf("A", "웨이팅").getChosen() == 0);

		// 17. 시연 모드: 실제 기록 파일을 바꾸지 않고, 끝내면 원래 기록으로 돌아온다
		File t17 = new File(dir, "t17.txt");
		AppState demo = newState(list, t17);
		demo.submit(exp("A", UseMode.VISIT, D, Experience.GOOD));
		String before = Files.readString(t17.toPath(), StandardCharsets.UTF_8);
		demo.resetDemoShop("A");
		check("시연 밖 초기화 차단", demo.progress().isLit("A"));
		demo.startDemo();
		demo.loadPreset(2);
		check("시연 상태 불러오기", demo.progress().getLitCount() == 2);
		demo.demoSpirit(SpiritStage.CANDLE);
		demo.demoGain();
		check("경험치 시연은 지도 유지", demo.progress().getLitCount()==2 && demo.progress().getXp()==10);
		demo.demoLevelUp();
		check("등불로 성장", demo.progress().getStage()==SpiritStage.LANTERN && demo.earnedXp());
		String resetId = demo.getMine().get(0).getShopId();
		demo.resetDemoShop(resetId);
		check("한 가게만 초기화", !demo.progress().isLit(resetId) && demo.progress().getLitCount()==1 && demo.progress().getXp()==10);
		demo.demoSpirit(SpiritStage.LANTERN);
		demo.demoMap(0);
		check("지도 시연은 정령 유지", demo.progress().getStage()==SpiritStage.LANTERN && demo.progress().getLitCount()==0);
		demo.demoSpirit(SpiritStage.GALAXY_GLOW);
		demo.demoLevelUp();
		check("마지막 단계 유지", demo.progress().getXp()==1000);
		demo.endDemo();
		check("시연 끝나면 원래 기록", demo.progress().getXp() == 10 && Files.readString(t17.toPath(), StandardCharsets.UTF_8).equals(before));

		// 18. 이메일 인증 로그인
		check("이메일 형식 검사", User.isValidEmail("Kee@Gmail.com ") && !User.isValidEmail("kee@") && !User.isValidEmail("kee.gmail.com"));
		java.time.Instant[] now = {java.time.Instant.parse("2026-12-14T03:00:00Z")};
		EmailVerifier ev = new EmailVerifier(() -> now[0]);
		AccountService acc = new AccountService(new File(dir, "accounts"), ev);
		String code = ev.send("kee@gmail.com");
		check("인증번호 6자리", code.matches("\\d{6}"));
		check("30초 안에 다시 받기 막기", throwsState(() -> ev.send("kee@gmail.com")));
		check("틀린 번호 거절", ev.check("kee@gmail.com", code.equals("000000") ? "111111" : "000000") == EmailVerifier.Result.WRONG);
		check("처음 이메일은 새 회원", acc.isNewEmail("KEE@gmail.com"));
		User kee = acc.login("KEE@gmail.com ", code, D);
		check("맞는 번호로 로그인·가입", kee != null && !acc.isNewEmail("kee@gmail.com"));
		check("한 번 쓴 번호는 다시 못 씀", throwsState(() -> acc.login("kee@gmail.com", code, D)));
		check("로그인 유지", acc.remembered() != null && acc.remembered().getId().equals(kee.getId()));
		check("주소 가리기", kee.maskedEmail().equals("ke**@gmail.com"));
		now[0] = now[0].plusSeconds(60);
		String c2 = ev.send("kee@gmail.com");
		now[0] = now[0].plusSeconds(301);
		check("5분 지나면 만료", ev.check("kee@gmail.com", c2) == EmailVerifier.Result.EXPIRED);
		now[0] = now[0].plusSeconds(60);
		ev.send("min@gmail.com");
		for (int i = 0; i < 4; i++) ev.check("min@gmail.com", "999999x");
		check("5번 틀리면 다시 받아야 함", ev.check("min@gmail.com", "999999x") == EmailVerifier.Result.TOO_MANY);
		acc.forget();
		check("로그아웃하면 유지 안 함", acc.remembered() == null);

		// 18-0. 시연용 계정으로 바로 로그인 (두 번 연달아 눌러도 된다)
		check("첫 로그인 학교 미선택", !acc.hasSchool(kee));
		acc.selectHansung(kee);
		User demoUser = acc.demoLogin(D);
		check("학교 선택 계정별 저장", acc.hasSchool(kee) && !acc.hasSchool(demoUser));
		check("시연 계정 로그인", demoUser.getEmail().equals(AccountService.DEMO_EMAIL) && acc.remembered().getId().equals(demoUser.getId()));
		check("시연 계정 연달아 로그인", acc.demoLogin(D).getId().equals(demoUser.getId()));
		acc.forget();

		// 18-1. 로그인 전 기록은 처음 로그인한 회원에게 옮겨진다
		File legacyBase = new File(dir, "legacy");
		legacyBase.mkdirs();
		new ExperienceFile(new File(legacyBase, "my-experiences.txt")).save(List.of(exp("A", UseMode.VISIT, D, Experience.GOOD)));
		EmailVerifier lev = new EmailVerifier(() -> now[0]);
		AccountService lacc = new AccountService(legacyBase, lev);
		User first = lacc.login("first@gmail.com", lev.send("first@gmail.com"), D);
		check("예전 기록이 첫 회원에게 옮겨짐", lacc.recordsOf(first).load().size() == 1 && !new File(legacyBase, "my-experiences.txt").exists());

		// 18-2. 실제 자료와 가상 자료의 기록은 폴더가 나뉜다 (가상 식당 기록이 실제 식당에 붙지 않게)
		File dsBase = new File(dir, "datasets");
		EmailVerifier dev = new EmailVerifier(() -> now[0]);
		AccountService virt = new AccountService(dsBase, dev);
		User same = virt.login("same@gmail.com", dev.send("same@gmail.com"), D);
		AccountService realAcc = new AccountService(dsBase, new EmailVerifier(), "hansung");
		check("자료마다 기록 파일이 다름", !virt.recordsOf(same).getFile().equals(realAcc.recordsOf(same).getFile()));
		virt.recordsOf(same).save(List.of(exp("A", UseMode.VISIT, D, Experience.GOOD)));
		check("가상 자료 기록은 실제 자료에서 안 보임", realAcc.recordsOf(same).load().isEmpty());

		// 19. 회원마다 기록이 따로, 둘러보기는 쓰기 불가
		AppState guest = new AppState(list, new MapLayout(), new ArrayList<>(), new VoteFile());
		check("둘러보기는 리뷰 불가", !guest.canWrite() && throwsState(() -> guest.submit(exp("A", UseMode.VISIT, D, Experience.GOOD))));
		check("둘러보기는 투표 불가", throwsState(() -> guest.chooseVote("A", "웨이팅", 0)));
		guest.signIn(kee, acc.recordsOf(kee), acc.votesOf(kee));
		guest.submit(exp("A", UseMode.VISIT, D, Experience.GOOD));
		String c3 = ev.send("min@gmail.com".replace("min", "jun"));
		User jun = acc.login("jun@gmail.com", c3, D);
		guest.signIn(jun, acc.recordsOf(jun), acc.votesOf(jun));
		check("다른 회원은 기록이 비어 있음", guest.progress().getXp() == 0);
		guest.signIn(kee, acc.recordsOf(kee), acc.votesOf(kee));
		check("원래 회원 기록 그대로", guest.progress().getXp() == 10);
		guest.signOut();
		check("로그아웃하면 둘러보기", guest.getUser() == null && !guest.canWrite() && guest.progress().getXp() == 0);

		System.out.println();
		System.out.println("통과 " + pass + "개, 실패 " + fail + "개");
		System.exit(fail == 0 ? 0 : 1);
	}

	private static RestaurantList sampleList(File dir) throws Exception {
		File f = new File(dir, "reviews.txt");
		try (FileWriter w = new FileWriter(f, StandardCharsets.UTF_8)) {
			w.write("식당|A|가가 식당|한식|100|-|-|100|100|Z1\n분석|450\n"
					+ "리뷰|A-1|2026-10-01|방문|3|줄이 길고 비쌌어요.|웨이팅=줄이 길고|가격=비쌌어요\n"
					+ "리뷰|A-2|2026-11-02|방문|4|맛있지만 기다렸어요.|웨이팅=기다렸어요\n"
					+ "리뷰|A-2|2026-11-02|방문|4|같은 리뷰가 또 있음|웨이팅=또\n"
					+ "식당|B|나나 식당|분식|200|-|-|200|200|Z1\n분석|40\n"
					+ "식당|C|다다 식당|중식|300|-|-|300|300|Z1\n분석|0\n");
		}
		return new ReviewFile(f).read();
	}

	private static void testDistributions() throws Exception {
		var voices = new ShopVoices("A",List.of(
				Experience.parse("1","A",UseMode.VISIT,D,"웨이팅=10분 미만,맛=조금 아쉬웠어요",""),
				Experience.parse("2","A",UseMode.VISIT,D,"웨이팅=10~30분","점심 대기"),
				exp("A",UseMode.VISIT,D,Experience.GOOD),
				exp("A",UseMode.VISIT,D,Experience.FORGOT),
				Experience.parse("3","A",UseMode.DELIVERY,D,"배달 지연=10~19분 늦었어요,맛=조금 아쉬웠어요",""),
				exp("A",UseMode.DELIVERY,D,Experience.GOOD),
				exp("A",UseMode.DELIVERY,D,Experience.FORGOT),
				exp("B",UseMode.DELIVERY,D,"배달 지연")));
		check("방문 전용 항목 분모",voices.validFor("웨이팅")==3 && voices.validFor("서비스")==3);
		check("배달 전용 항목 분모",voices.validFor("배달 지연")==2 && voices.validFor("포장 불량")==2);
		check("공통 항목 분모",voices.validFor("맛")==5 && voices.validFor("위생")==5
				&& voices.validFor("음식량")==5 && voices.validFor("가격")==5);
		check("유효 후기 기준 비율",voices.getBad()==3 && voices.getValid()==5
				&& VoicesScreen.percent(voices.getItemCounts().get("웨이팅"),voices.validFor("웨이팅"))==67
				&& VoicesScreen.percent(voices.getItemCounts().get("배달 지연"),voices.validFor("배달 지연"))==50);
		check("웨이팅 구간 순서와 빈 구간",List.copyOf(voices.levelsOf("웨이팅").keySet()).equals(
				List.of("10분 미만","10~30분","30분 넘게")) && List.copyOf(voices.levelsOf("웨이팅").values()).equals(List.of(1,1,0)));
		check("배달 지연 네 구간",List.copyOf(voices.levelsOf("배달 지연").values()).equals(List.of(0,1,0,0)));
		check("글 없는 응답 포함, 관련 글은 별도",voices.getItemCounts().get("웨이팅")==2 && voices.storyCounts().get("웨이팅")==1);
		check("공통 선택지 합산",List.copyOf(voices.levelsOf("맛").values()).equals(List.of(2,0,0)));
		var old = new ShopVoices("A",List.of(
				Experience.parse("4","A",UseMode.VISIT,D,"웨이팅=10분 이내",""),
				Experience.parse("5","A",UseMode.DELIVERY,D,"배달 지연=10~20분 늦음",""),
				Experience.parse("6","A",UseMode.VISIT,D,"웨이팅","")));
		check("예전 시간 구간 보존",old.levelsOf("웨이팅").get("10분 이내")==1 && old.levelsOf("웨이팅").get("10분 미만")==0
				&& old.levelsOf("배달 지연").get("10~20분 늦었어요")==1 && old.levelsOf("배달 지연").get("10~19분 늦었어요")==0);
		check("세부 답 없는 과거 기록",old.levelsOf("웨이팅").get("세부 응답 없음")==1);
		for (ShopVoices data : List.of(voices,old))
			data.getItemCounts().forEach((key,n) -> check(key+" 분포 합계",data.levelsOf(key).values().stream().mapToInt(Integer::intValue).sum()==n));
		javax.swing.SwingUtilities.invokeAndWait(() -> {
			for (String key : voices.storyCounts().keySet()) {
				var chart = VoicesScreen.distribution(voices,key);
				chart.setSize(282,chart.getPreferredSize().height);
				chart.doLayout();
				var bars = (javax.swing.JPanel)chart.getComponent(1);
				check(key+" 분포 표시 폭과 행 수",bars.getWidth()>=64 && bars.getComponentCount()==voices.levelsOf(key).size());
			}
		});
	}

	private static AppState newState(RestaurantList list, File store) throws Exception {
		return new AppState(list, new MapLayout(), new ArrayList<>(), new ExperienceFile(store));
	}

	// 불편 항목이면 첫 번째 정도를 함께 고른다
	private static Experience exp(String shop, UseMode mode, LocalDate date, String answer) {
		String[] lv = ComplaintLevels.of(answer);
		return new Experience(Experience.newId(), shop, mode, date, List.of(answer),
				lv.length > 0 ? Map.of(answer, lv[0]) : null, "");
	}

	private interface Body { void run() throws Exception; }

	private static boolean throwsState(Body b) {
		try { b.run(); return false; } catch (IllegalStateException e) { return true; } catch (Exception e) { return false; }
	}

	private static boolean throwsArg(Body b) {
		try { b.run(); return false; } catch (IllegalArgumentException e) { return true; } catch (Exception e) { return false; }
	}

	private static void check(String name, boolean ok) {
		if (ok) pass++; else fail++;
		System.out.println((ok ? "  통과  " : "  실패  ") + name);
	}
}
