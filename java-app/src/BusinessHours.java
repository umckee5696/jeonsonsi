import java.awt.Color;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 가게 하나의 영업시간: 여는 시각, 닫는 시각(자정을 넘길 수 있다), 브레이크 타임, 정기 휴무 요일.
// 지금 시각을 주면 영업 중 / 곧 영업 종료 / 곧 영업 시작 / 영업 종료 중 하나와 안내 글을 돌려준다
class BusinessHours {
	static final int SOON_MINUTES = 30;   // 닫기·열기 30분 전부터 "곧"
	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
	private static final String DAYS = "월화수목금토일";

	enum State {
		OPEN("영업 중", new Color(52, 199, 89)),
		CLOSING_SOON("곧 영업 종료", new Color(255, 159, 10)),
		OPENING_SOON("곧 영업 시작", new Color(100, 170, 255)),
		CLOSED("영업 종료", new Color(150, 160, 175));

		final String label;
		final Color color;

		State(String label, Color color) {
			this.label = label;
			this.color = color;
		}
	}

	// 상태와 함께 보여 줄 글 (예: "21:00까지", "17:00 오픈", "오늘 휴무")
	static class Status {
		final State state;
		final String detail;

		Status(State state, String detail) {
			this.state = state;
			this.detail = detail;
		}
	}

	private final LocalTime open, close;
	private final LocalTime breakStart, breakEnd;   // 없으면 null
	private final DayOfWeek dayOff;                 // 없으면 null

	BusinessHours(LocalTime open, LocalTime close, LocalTime breakStart, LocalTime breakEnd, DayOfWeek dayOff) {
		this.open = open;
		this.close = close;
		this.breakStart = breakStart;
		this.breakEnd = breakEnd;
		this.dayOff = dayOff;
	}

	// 하루치 영업 구간들. 자정을 넘기면 다음 날 시각으로 끝난다. 휴무일이면 비어 있다
	private List<LocalDateTime[]> spansOf(LocalDate day) {
		List<LocalDateTime[]> spans = new ArrayList<>();
		if (dayOff != null && day.getDayOfWeek() == dayOff) return spans;
		LocalDateTime start = day.atTime(open);
		LocalDateTime end = !close.isAfter(open) ? day.plusDays(1).atTime(close) : day.atTime(close);
		if (breakStart != null) {
			spans.add(new LocalDateTime[] {start, day.atTime(breakStart)});
			spans.add(new LocalDateTime[] {day.atTime(breakEnd), end});
		} else {
			spans.add(new LocalDateTime[] {start, end});
		}
		return spans;
	}

	Status statusAt(LocalDateTime now) {
		// 어제 열어 자정을 넘긴 구간까지 보려고 어제부터 본다
		List<LocalDateTime[]> spans = new ArrayList<>();
		for (int d = -1; d <= 7; d++) spans.addAll(spansOf(now.toLocalDate().plusDays(d)));

		for (LocalDateTime[] s : spans) {
			if (!now.isBefore(s[0]) && now.isBefore(s[1])) {
				long left = ChronoUnit.MINUTES.between(now, s[1]);
				if (left <= SOON_MINUTES) return new Status(State.CLOSING_SOON, s[1].format(HM) + " 마감");
				return new Status(State.OPEN, s[1].format(HM) + "까지");
			}
		}
		for (LocalDateTime[] s : spans) {
			if (s[0].isAfter(now)) {
				long wait = ChronoUnit.MINUTES.between(now, s[0]);
				if (wait <= SOON_MINUTES) return new Status(State.OPENING_SOON, s[0].format(HM) + " 오픈");
				boolean today = s[0].toLocalDate().equals(now.toLocalDate());
				boolean dayOffToday = dayOff != null && now.getDayOfWeek() == dayOff;
				if (dayOffToday) return new Status(State.CLOSED, "오늘 휴무");
				if (today && breakStart != null && !now.toLocalTime().isBefore(breakStart) && now.toLocalTime().isBefore(breakEnd))
					return new Status(State.CLOSED, "브레이크 타임 · " + s[0].format(HM) + " 오픈");
				return new Status(State.CLOSED, (today ? "" : dayName(s[0].toLocalDate(), now.toLocalDate()) + " ") + s[0].format(HM) + " 오픈");
			}
		}
		return new Status(State.CLOSED, "");
	}

	private static String dayName(LocalDate day, LocalDate today) {
		if (day.equals(today.plusDays(1))) return "내일";
		return DAYS.charAt(day.getDayOfWeek().getValue() - 1) + "요일";
	}

	// hours.txt: 식당 ID|여는 시각|닫는 시각|브레이크(15:00-17:00 또는 -)|휴무 요일(월~일 또는 -)
	// 파일이 없으면 빈 표를 돌려준다 (영업 상태를 보여 주지 않는다)
	static Map<String, BusinessHours> load(File file) throws IOException {
		Map<String, BusinessHours> map = new HashMap<>();
		if (!file.exists()) return map;
		try (BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
			String line;
			while ((line = in.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				String[] p = line.split("\\|");
				LocalTime bs = null, be = null;
				if (!p[3].equals("-")) {
					String[] b = p[3].split("-");
					bs = LocalTime.parse(b[0]);
					be = LocalTime.parse(b[1]);
				}
				DayOfWeek off = p[4].equals("-") ? null : DayOfWeek.of(DAYS.indexOf(p[4].charAt(0)) + 1);
				map.put(p[0], new BusinessHours(LocalTime.parse(p[1]), LocalTime.parse(p[2]), bs, be, off));
			}
		}
		return map;
	}
}
