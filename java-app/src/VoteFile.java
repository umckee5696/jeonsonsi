import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

// votes.txt: "요즘은 어때요?" 숫자를 읽고 저장한다.
// 한 줄 형식: 식당|방문 또는 배달|항목|지금도 그래요|저는 좋았어요|최근에 나아졌어요|내 선택(-1이면 안 고름)
class VoteFile {
	private File file;

	VoteFile(File file) {
		this.file = file;
	}

	// 파일의 숫자를 식당 목록의 각 항목에 넣는다. 파일이 없으면 모두 0에서 시작한다
	void load(RestaurantList list) throws IOException {
		if (!file.exists()) return;
		BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8));   // 윈도우에서도 한글이 깨지지 않게 UTF-8로 읽는다
		try {
			String line;
			while ((line = in.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				String[] p = line.split("\\|");
				Restaurant r = list.find(p[0]);
				if (r == null) continue;
				Weakness w = r.getTab(p[1]).find(p[2]);
				if (w == null) continue;
				w.getVotes().set(Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6]));
			}
		} finally {
			in.close();
		}
	}

	// 모든 항목의 숫자를 파일에 다시 쓴다 (버튼을 누를 때마다 부른다)
	void save(RestaurantList list) throws IOException {
		FileWriter out = new FileWriter(file, StandardCharsets.UTF_8);   // 읽을 때와 같은 UTF-8로 쓴다
		try {
			out.write("# 식당|방문 또는 배달|항목|지금도 그래요|저는 좋았어요|최근에 나아졌어요|내 선택(-1이면 안 고름)\n");
			for (Restaurant r : list.getAll()) {
				for (String kind : new String[] {"방문", "배달"}) {
					for (Weakness w : r.getTab(kind).getItems()) {
						Votes v = w.getVotes();
						out.write(r.getName() + "|" + kind + "|" + w.getName() + "|" + v.getCount(0) + "|"
								+ v.getCount(1) + "|" + v.getCount(2) + "|" + v.getChosen() + "\n");
					}
				}
			}
		} finally {
			out.close();
		}
	}
}
