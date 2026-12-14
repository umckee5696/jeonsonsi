import java.util.*;
import java.util.regex.*;

// 한 절에서 대상과 아쉬움을 연결한다. 분류에는 공백 없는 글을 쓰고, 근거는 원문에서 자른다.
final class ReviewClassifier {
	private record Rule(String item, Pattern pattern) {
		Rule(String item, String regex) { this(item, Pattern.compile(regex)); }
	}

	// 대상 없이도 의미가 분명하거나, 특정 대상과 함께 나와야 하는 표현.
	private static final Rule[] RULES = {
		new Rule("가격", "비싸|비쌌|비쌉|비쌈|비싼(?:편|감|거같|것같|느낌)|(?:가격|금액).{0,7}(?:부담|높아|사악|세다|의문|너무올랐)|가성비.{0,4}(?:떨어|안좋|"
				+ "나쁘)|돈이?아까|이가격이면다른"),
		new Rule("음식량", "(?<![다모영취])양(?:이|도|은|자체가)?(?:생각보다|가격대비|좀|살짝|조금|많이|너무|다소|확|진짜){0,3}(?:적[다어었은고음네긴습지더게]|"
				+ "작[다아았]|줄었|줄어|부족|속이|속입)|(?:고기|건더기|내용물|토핑|밥|면|해물|야채|살|회)(?:이|가|은|는|도)(?:너무|좀|많이|넘|조금)?(?:적어|적었|적게|부실|"
				+ "거의없)|양에비해비|(?:쪼금|너무조금)주|(?:밥|양이).{0,4}(?:숟가락|수저|개|조각).{0,2}밖에안|(?:먹기엔|먹기에).{0,4}부족"),
		new Rule("위생", "비위생|불결|지저분|더러[워웠]|더럽[다고네습]|머리카락|이물질|물때|곰팡이|바퀴벌레|초파리|날파리|벌레가|"
				+ "(?:주방|화장실|컵|그릇|수저|식탁|테이블|바닥|의자|접시).{0,6}(?:끈적|안닦|안닦여|먼지|악취|닦지않)|"
				+ "(?:청소|위생|청결).{0,7}(?:안돼|안되|안된|안좋|안쓰|쓰셔야|불량|엉망|나쁘|신경좀|개선|느낌은없)|깨끗하지않|깔끔하지않|깔끔한편은아니|맨손으로|마스크(?:없이|"
				+ "벗고)|(?:접시|그릇).{0,4}재사용|행주.{0,4}쉰[네내]|이가[뿌부]러진그릇"),
		new Rule("서비스", "불친절|무뚝뚝|무례|퉁명|반말|친절했으면|기분.{0,4}(?:상했|상함|나빴|나쁘|나빠|별로)|불쾌|"
				+ "(?:직원|알바|사장님|종업원|응대|전화받은분).{0,10}(?:화내|한숨|짜증|(?<!너)무시[하했한당]|친절하지않|안친절|공격적|초심을잃|이해도부족|최악)|"
				+ "주문.{0,6}(?:누락|까먹|잘못나|빠졌|실수)|화풀이|언짢.{0,6}말투|기분이?상하|안물어보"),
		new Rule("웨이팅", "(?:웨이팅|줄이|대기|기다림).{0,6}(?:길[어었더고다긴네지]|깁니|너무길|오래|힘들|점심시간을다)|"
				+ "(?:한참|오래|분넘게|시간넘게).{0,3}기다[렸려리린림]|(?:메뉴|음식|주문|나오는|나오기).{0,10}(?:오래걸|늦게나|늦었|늦어요|느려|느림)|너무오래걸|"
				+ "기다.{0,7}불편|웨이팅.{0,5}급당황|(?:웨이팅|대기|기다렸).{0,9}[ㅠㅜ]|줄이너무길"),
		new Rule("좌석", "(?:좌석|매장|가게|자리|테이블|의자|간격|공간|홀|내부|장소).{0,6}(?:좁|불편|협소|붙어있|작아서불편|크진않)|비좁|^(?:조금|좀|많이|"
				+ "살짝)?좁(?:아|았|은|고|음|다|$)|좁은테이블"),
		new Rule("소음", "시끄[럽러]|시끌시끌|소음.{0,5}(?:심|커|크)|대화.{0,4}(?:힘들|어려)"),
		new Rule("포장", "(?:포장|용기|개봉).{0,9}(?:터졌|새서|샜|누락|불편|깨졌|엉망|망가|안돼|개선|빠졌)"),
		new Rule("배달 지연", "배달.{0,9}(?:늦었|너무늦|오래걸|지연됐)"),
		new Rule("맛", "(?<!입)맛(?:이|은|도)?(?:너무|정말|좀|많이)?(?:없(?:[다음어었네습고는]|$)|변했|변한|떨어|이상[해하했]|안나|안좋|모르겠|그냥그럼|텁텁|"
				+ "내려갔|부족|평범했)|노맛|"
				+ "(?<!진)짜[요서고네더긴]|너무짜(?!장)|짰[어네고]|싱겁|싱거[워웠]|느끼[해했]|질기[고더네다]|질겨|질겼|눅눅(?!의경계)|퍽퍽[해했]|"
				+ "비려|비렸|잡내|누린내|비린내|탄맛|미지근|면이?잘?불[어었]|다식[어었]|(?:국물|소스|간이|풍미).{0,5}부족|너무(?:달아|달고|느끼|딱딱|매워)|딱딱해서|"
				+ "예전만.{0,3}못하|맛있는지.{0,3}모르겠|예전같지않")
	};

	private static final Rule[] TARGETS = {
		new Rule("위생", "위생|청결|청소|화장실"),
		new Rule("가격", "가격|가성비|금액"),
		new Rule("음식량", "(?<![다모영취])양(?=[이은도좀적부아])|분량|건더기|내용물"),
		new Rule("웨이팅", "웨이팅|대기시간|기다림"),
		new Rule("서비스", "서비스(?!로|도?주|를?받|로는)|응대|직원|사장님|알바|말투|친절도"),
		new Rule("좌석", "좌석|의자|자리|테이블간격"),
		new Rule("소음", "소음"),
		new Rule("포장", "포장|용기"),
		new Rule("배달 지연", "배달시간"),
		new Rule("맛", "(?<!입)맛(?!있|집|나|좋)|국물|튀김|소스|식감|육수|풍미|고기|면발|음식|갈비탕|냉면|라멘|찌개|덮밥|초밥")
	};

	// 단독으로는 대상이 모호한 표현과, 부정·전언·비교 등 오탐을 줄이는 문맥.
	private static final Pattern OPINION = Pattern.compile("아쉽|아쉬|별로|그닥|그저그래|그냥그래|실망|최악|예전만못|예전같지않|쏘쏘");
	private static final Pattern SENTENCE = Pattern.compile("[.!?。！？;\\n]+");
	private static final Pattern BREAK = Pattern.compile("(?<![0-9]),|,(?![0-9])|하지만|지만|는데|은데|"
				+ "(?<=한)데|으나|다만|근데|그래도");
	private static final Pattern OTHER = Pattern.compile("다른(?:.{0,5}집|가게|곳|매장|지점|데꺼)|다른데서|타지점|옆집|맞은편|건너편|보통다른");
	private static final Pattern NEGATED = Pattern.compile("^(?:이|가|도|는|은|을|를|한|함|하|하진|하지|하거나|게|기|지|진|지도|지는|"
				+ "지두|지않을|럽지|다|다는느낌|다는생각|적이){0,3}"
			+ "(?:전혀|하나도|아예|별로|거의|일절|딱히|많이|그렇게)?(?:않|없|아니|못느|안나|안난|안났|안느|안해|안하|나지않|느껴지지않|하지않|지않|할필요없)");
	private static final Pattern REPORT = Pattern.compile("^.{0,8}(?:(?:다는|라는|다는분|다고|다는말|한단|한|다는사람)(?:리뷰|후기|"
				+ "말|글|평|분|사람|들었|편견|소문)|는글을|는분도|는후기|는리뷰|편견|걱정|까봐|줄알|기우|할까|생각했|보이|보일|보였|기전에|할뻔|할줄|지않|진않|지도않)");
	private static final Pattern ACCEPTED = Pattern.compile("아깝지않|값(?:을|은)?(?:해|했|하[는네더죠고]|한[다듯]|합니다)|가치가?있|납득이?돼|이해돼|이해가됐|충분히만족|"
				+ "오히려좋|딱좋|금방들어|기다릴만");
	private static final Pattern DENIAL = Pattern.compile("^(?:막상|실제로|실제론|먹어보|먹으니|지금은|이제는|여긴|여기는|시간이지|"
				+ ".{1,6}점은|전혀|생각보다|알고보니|의외로).{0,14}(?:좋|괜찮|맛있|친절|아니|않|없|만족|깔끔)");
	private static final Pattern PREFIX = Pattern.compile("(?:안|하나도|전혀|덜|별로|딱히|절대|그리)$");
	private static final Pattern PERSONAL = Pattern.compile("사진|못찍|이사|못가|못와|멀어|배불|못먹|멀리|헤어지|집근처|못시|일정");
	private static final Pattern FREE = Pattern.compile("서비스(?:로|주|도주|를주|받|까지주|도받|를받)");
	private static final Pattern TASTE_OK = Pattern.compile("^.{0,11}(?:없[고어구다음네]|안남|안난|하나도없)|싹잡|잡아주|제거|나지않|"
				+ "하나없|전혀없|하나도안|안나|안난|잡아줘|못느|못먹는|없을수|는메뉴가없|사라졌|없기힘|안느껴");
	private static final Pattern PRICE_OK = Pattern.compile("비싼(?:재료|만큼|이유)|비싼가했|비싼거같죠|비싸다고느끼실|비싸다는느낌|"
				+ "[0-9]원(?:더)?비싸|비싸게라도");
	private static final Pattern PRAISE = Pattern.compile("맛있어서|맛나서|너무맛있다보니|맛있다보니");
	private static final Pattern RETRACT = Pattern.compile("^(?:나쁘진않|나쁘지않|먹어보니|오히려|편견|그런건아니)|아깝지않|기다릴가치|그만한가치|이해가됐");
	private static final Pattern PERSONAL_QUANTITY = Pattern.compile("(?:제가|저는|원래|평소)양|양이?적은편|적은것같다고|줄었다싶|적고깔끔|적어딱좋");
	private static final Pattern INDIRECT = Pattern.compile("별로안좋아|생각마세|라고생각하지|실망하게마련|잘못하면|처음에는?.{0,10}보일");
	// 다른 지점이나 일반론을 현재 가게의 평가로 옮기지 않는다.
	private static final Pattern COMPARISON = Pattern.compile("^(?:여기|여긴|이곳|이집|이번엔|반면|이매장|이지점)|^.{1,8}(?:점|지점|매장)(?:은|에서는|에선)");
	private static final Pattern GENERAL = Pattern.compile("보통|대개|대부분|가끔|간혹|다른|매장은|지점은|점에서는");
	private static final Pattern HEARSAY = Pattern.compile("^.{0,6}(?:다는|단|라는|란|다고|했던|하던|한단)(?:얘기|이야기|댓글|평가|소리|후기|리뷰|분|글)|^.{0,4}(?:한|운|런|던|긴|는)(?:집|곳|가게)들?(?:도|이|은|을|에서)");
	private static final Pattern INFO_SEAT = Pattern.compile("협소한편|협소하긴|좁은편");
	private static final Pattern WAIT_COMPLAINT = Pattern.compile("너무|넘길|오래|한참|힘들|불편|아쉽|아쉬|지쳤|급당황|점심시간을다|[ㅠㅜ]");
	private static final Pattern VALUE_ACCEPTED = Pattern.compile("아깝지않|값(?:을|은)?(?:해|했|하[는네더죠고]|한[다듯]|합니다)|"
			+ "그만한가치|가치가?있|납득이?돼|이해돼|이해가됐|비싸지않|비싼건아니");
	private static final Pattern VALUE_DENIED = Pattern.compile("값(?:을|은)?(?:못|안|하지않)|가치(?:가|는)?(?:없|있지않)|아깝(?!지않)|납득이?안");
	private static final Pattern ADVICE = Pattern.compile("^(?:게해달|게해주|게드|게먹|다고하|다고들|긴해도|기전에|다고느끼실|다고생각했)");

	static Map<String,String> classify(String text) {
		Map<String,String> marks = new LinkedHashMap<>();
		for (String sentence : SENTENCE.split(text)) classifySentence(sentence,marks);
		return marks;
	}

	private static void classifySentence(String sentence, Map<String,String> marks) {
		String[] clauses = BREAK.split(sentence);
		for (int i=0; i<clauses.length; i++) {
			String raw = clauses[i].strip();
			if (raw.isEmpty()) continue;
			String s = compact(raw);
			String next = i+1 < clauses.length ? compact(clauses[i+1]) : "";
			if (OTHER.matcher(s).find()) continue;
			if (GENERAL.matcher(s).find() && COMPARISON.matcher(next).find()) continue;
			for (Rule rule : RULES) {
				Matcher m = rule.pattern.matcher(s);
				while (m.find()) add(marks,rule.item,raw,s,next,m.start(),m.end());
			}
			// '아쉬워요'만 있는 글은 확정하지 않는다. 가장 가까운 대상의 평가만 연결한다.
			Matcher opinion = OPINION.matcher(s);
			while (opinion.find()) {
				int closest = -1;
				String item = null;
				for (Rule target : TARGETS) {
					Matcher m = target.pattern.matcher(s).region(0,opinion.start());
					while (m.find()) {
						if (m.start() <= closest || opinion.start()-m.end()>8) continue;
						String gap = s.substring(m.end(),opinion.start());
						if (PERSONAL.matcher(gap).find() || gap.contains("좋") || gap.contains("맛있")) continue;
						item = target.item;
						closest = m.start();
					}
				}
				if (item != null) add(marks,item,raw,s,next,opinion.start(),opinion.end());
			}
		}
	}

	// 긴 절은 단서 앞뒤의 낱말만 남긴다. 정규화한 문자열 자체를 형광펜으로 넘기지 않는다.
	private static String excerpt(String raw, int start, int end) {
		if (raw.length() <= 46) return raw;
		int count = 0, left = 0, right = raw.length();
		for (int i=0; i<raw.length(); i++) {
			if (Character.isWhitespace(raw.charAt(i)) || Character.isSpaceChar(raw.charAt(i))) continue;
			if (count == start) left = Math.max(0,i-14);
			if (++count == end) {
				right = Math.min(raw.length(),i+12);
				break;
			}
		}
		if (left > 0 && Character.isLowSurrogate(raw.charAt(left))) left--;
		if (right < raw.length() && Character.isLowSurrogate(raw.charAt(right))) right++;
		return raw.substring(left,right).strip();
	}

	private static final Pattern SPACE = Pattern.compile("(?U)\\s+");
	private static String compact(String text) {
		return SPACE.matcher(text).replaceAll("").replace("맛잇","맛있").replace("별루","별로");
	}

	private static void add(Map<String,String> marks, String item, String raw, String s, String next, int start, int end) {
		if (marks.containsKey(item)) return;
		String before = s.substring(0,start), after = s.substring(end);
		if (PREFIX.matcher(before).find() || NEGATED.matcher(after).find() || REPORT.matcher(after).find()) return;
		if (ADVICE.matcher(after).find()) return;
		if (!item.equals("가격") && (DENIAL.matcher(next).find() || RETRACT.matcher(next).find())) return;
		if (HEARSAY.matcher(after).find()) return;
		if ((s.startsWith("아쉽",start) || s.startsWith("아쉬",start)) && next.startsWith("괜찮")) return;
		if (INDIRECT.matcher(s).find()) return;

		// 예: '비싸지만 그만한 값 해요', '서비스로 주셨어요', '잡내가 전혀 없어요'.
		switch (item) {
			case "가격" -> {
				// 맛에 대한 칭찬만으로는 가격을 납득했다고 볼 수 없다.
				if (PRICE_OK.matcher(s).find() || before.endsWith("보다는")) return;
				if (VALUE_ACCEPTED.matcher(s+next).find() && !VALUE_DENIED.matcher(s+next).find()) return;
				if (s.contains("부담") && s.contains("안심")) return;
			}
			case "웨이팅" -> {
				if (!WAIT_COMPLAINT.matcher(s).find() || ACCEPTED.matcher(s+next).find()) return;
				if (next.startsWith("평일") || s.endsWith("어서왔") || next.contains("예약하면편")) return;
			}
			case "음식량" -> {
				if (PERSONAL_QUANTITY.matcher(s).find() || PRAISE.matcher(before).find()
						|| before.endsWith("원래") || ACCEPTED.matcher(after).find()) return;
			}
			case "서비스" -> {
				if (next.matches(".{0,6}친절.*")) return;
				if (FREE.matcher(s).find() && OPINION.matcher(s.substring(start,end)).find()) return;
			}
			case "좌석" -> {
				if (next.contains("하기좋")) return;
				if (INFO_SEAT.matcher(s).find() && !s.matches(".*(?:너무|불편|힘들|아쉬|아쉽|[ㅠㅜ]).*")) return;
			}
			case "맛", "위생" -> {
				if (after.matches("^.{0,8}(?:메뉴|음식|게|것)(?:가|이|는|은)?(?:하나도|전혀|단하나도)?없.*")) return;
				if (after.contains("간딱맞") || next.startsWith("간딱맞")) return;
				if (s.endsWith("내") && next.matches("^(?:잡내|비린내|누린내)?.{0,5}(?:없|안나|안났).*")) return;
				if (TASTE_OK.matcher(after).find() || (after.startsWith("하거나") && after.contains("없"))) return;
			}
		}
		marks.put(item,excerpt(raw,start,end));
	}
}
