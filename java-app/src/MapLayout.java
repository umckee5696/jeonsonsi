import java.awt.Point;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// 약도의 뼈대: 지도 크기, 양 끝 지점, 큰길과 골목 (map/layout.txt 또는 real-data/layout.txt)
class MapLayout {
	static class Road {
		final String name;
		final boolean main;           // 큰길이면 true, 골목이면 false
		final List<Point> points;

		Road(String name, boolean main, List<Point> points) {
			this.name = name;
			this.main = main;
			this.points = points;
		}
	}

	static class Landmark {
		final String name;
		final Point at;

		Landmark(String name, Point at) {
			this.name = name;
			this.at = at;
		}
	}

	int width = 1000, height = 1600;
	String zoneId = "Z1", zoneName = "";
	final List<Road> roads = new ArrayList<>();
	final List<Landmark> landmarks = new ArrayList<>();

	static MapLayout read(File file) throws IOException {
		MapLayout m = new MapLayout();
		BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8));
		try {
			String line;
			while ((line = in.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				String[] p = line.split("\\|");
				switch (p[0]) {
					case "크기": m.width = Integer.parseInt(p[1]); m.height = Integer.parseInt(p[2]); break;
					case "구역": m.zoneId = p[1]; m.zoneName = p[2]; break;
					case "지점": m.landmarks.add(new Landmark(p[1], new Point(Integer.parseInt(p[2]), Integer.parseInt(p[3])))); break;
					case "큰길":
					case "골목":
						List<Point> pts = new ArrayList<>();
						for (String xy : p[2].trim().split("\\s+")) {
							String[] c = xy.split(",");
							pts.add(new Point(Integer.parseInt(c[0]), Integer.parseInt(c[1])));
						}
						m.roads.add(new Road(p[1], p[0].equals("큰길"), pts));
						break;
					default: break;
				}
			}
		} finally {
			in.close();
		}
		return m;
	}
}
