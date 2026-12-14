import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

// "요즘은 어때요?" 투표 파일 두 가지를 읽고 쓴다.
//   다른 손님 숫자 (votes.sample.txt): 식당 ID|항목|지금도 그래요|저는 좋았어요|최근에 나아졌어요
//   내 선택 (user-data/my-votes.txt): 식당 ID|항목|내 선택(0~2)
class VoteFile {
	private final Map<String, Votes> book = new HashMap<>();   // "식당 ID|항목" → 숫자

	// 식당·항목의 투표 (없으면 0에서 시작)
	Votes get(String shopId, String item) {
		return book.computeIfAbsent(shopId + "|" + item, k -> new Votes());
	}

	void loadOthers(File f) throws IOException {
		for (String[] p : lines(f))
			get(p[0], p[1]).setOthers(Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]));
	}

	// 내 선택을 모두 지운다 (로그아웃)
	void clearMine() {
		for (Votes v : book.values()) v.setChosen(-1);
	}

	// 내 선택을 모두 지우고 파일에서 다시 읽는다
	void loadMine(File f) throws IOException {
		clearMine();
		for (String[] p : lines(f)) get(p[0], p[1]).setChosen(Integer.parseInt(p[2]));
	}

	// 내 선택만 다시 쓴다 (임시 파일에 쓴 뒤 바꿔치기)
	void saveMine(File f) throws IOException {
		File dir = f.getAbsoluteFile().getParentFile();
		if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("저장 폴더를 만들지 못했어요: " + dir);
		File tmp = new File(dir, f.getName() + ".tmp");
		try (FileWriter out = new FileWriter(tmp, StandardCharsets.UTF_8)) {
			out.write("# 식당 ID|항목|내 선택(0 지금도 그래요, 1 저는 좋았어요, 2 최근에 나아졌어요)\n");
			for (Map.Entry<String, Votes> e : book.entrySet())
				if (e.getValue().getChosen() >= 0) out.write(e.getKey() + "|" + e.getValue().getChosen() + "\n");
		}
		try {
			Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException ex) {
			Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static java.util.List<String[]> lines(File f) throws IOException {
		java.util.List<String[]> out = new java.util.ArrayList<>();
		if (!f.exists()) return out;
		try (BufferedReader in = new BufferedReader(new FileReader(f, StandardCharsets.UTF_8))) {
			String line;
			while ((line = in.readLine()) != null) {
				line = line.trim();
				if (!line.isEmpty() && !line.startsWith("#")) out.add(line.split("\\|"));
			}
		}
		return out;
	}
}
