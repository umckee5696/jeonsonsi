import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

// 전손시 리뷰를 UTF-8 글 파일로 읽고 쓴다. 한 줄에 한 제출:
//   제출 ID|식당 ID|방문 또는 배달|날짜|응답|글
// 응답은 "다 좋았어요", "기억 안 나요", 또는 "항목=정도"를 쉼표로 이은 것 (예: 웨이팅=30분 넘게,가격=조금 비싸요)
// 글 안의 \ | 줄바꿈은 \\ \p \n 으로 바꿔 적어서 줄과 칸이 깨지지 않게 한다.
// 저장은 임시 파일에 다 쓴 뒤 원래 파일과 바꿔치기한다 (쓰다가 꺼져도 예전 기록은 남는다)
class ExperienceFile {
	private final File file;

	ExperienceFile(File file) {
		this.file = file;
	}

	File getFile() { return file; }

	// 파일이 없으면 빈 목록. 같은 제출 ID가 여러 번 있으면 처음 것만 쓴다
	List<Experience> load() throws IOException {
		List<Experience> out = new ArrayList<>();
		if (!file.exists()) return out;
		Set<String> seenIds = new HashSet<>();
		BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8));
		try {
			String line;
			int lineNo = 0;
			while ((line = in.readLine()) != null) {
				lineNo++;
				if (line.isBlank() || line.startsWith("#")) continue;
				String[] p = line.split("\\|", -1);
				try {
					Experience e = Experience.parse(p[0], p[1], UseMode.of(p[2]), LocalDate.parse(p[3]), p[4], unescape(p[5]));
					if (seenIds.add(e.getId())) out.add(e);
				} catch (RuntimeException ex) {
					throw new IOException(file.getName() + " " + lineNo + "번째 줄을 읽지 못했어요: " + ex.getMessage());
				}
			}
		} finally {
			in.close();
		}
		return out;
	}

	// 목록 전체를 다시 쓴다
	void save(List<Experience> list) throws IOException {
		File dir = file.getAbsoluteFile().getParentFile();
		if (dir != null && !dir.exists() && !dir.mkdirs())
			throw new IOException("저장 폴더를 만들지 못했어요: " + dir);
		File tmp = new File(dir, file.getName() + ".tmp");
		FileWriter out = new FileWriter(tmp, StandardCharsets.UTF_8);
		try {
			out.write("# 제출 ID|식당 ID|방문 또는 배달|날짜|응답|글\n");
			for (Experience e : list)
				out.write(e.getId() + "|" + e.getShopId() + "|" + e.getMode().getLabel() + "|" + e.getDate() + "|"
						+ e.answerField() + "|" + escape(e.getText()) + "\n");
		} finally {
			out.close();
		}
		try {
			Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException ex) {
			Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
	}

	static String escape(String s) {
		StringBuilder b = new StringBuilder();
		for (char c : s.toCharArray()) {
			if (c == '\\') b.append("\\\\");
			else if (c == '|') b.append("\\p");
			else if (c == '\n') b.append("\\n");
			else if (c != '\r') b.append(c);
		}
		return b.toString();
	}

	static String unescape(String s) {
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '\\' && i + 1 < s.length()) {
				char n = s.charAt(++i);
				b.append(n == 'p' ? '|' : n == 'n' ? '\n' : n);
			} else b.append(c);
		}
		return b.toString();
	}
}
