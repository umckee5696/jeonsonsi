import java.awt.Graphics2D;
import java.awt.Image;
import java.util.HashMap;
import java.util.Map;

// 정령 그림(icons/spirit)을 한 번만 읽어 두고 나눠 쓴다. 그림이 없으면 null (그리는 쪽에서 빛 원으로 대신한다)
class SpiritImages {
	private static final Map<String, Image> CACHE = new HashMap<>();

	// 정령 그림은 불꽃 끝이 위로 솟아 있어서, 상자 한가운데에 두면 둥근 몸통이 위로 떠 보인다.
	// 그래서 눈으로 보기에 가운데가 되도록 그림 크기의 4%만큼 아래로 내린다
	static final double OPTICAL_DROP = 0.04;

	// (x, y, size) 정사각형 안에 그림을 size × fraction 크기로, 눈으로 보는 가운데에 그린다
	static void draw(Graphics2D g2, SpiritStage stage, double x, double y, double size, double fraction) {
		Image img = of(stage);
		if (img == null) return;
		double d = size * fraction;
		double dx = x + (size - d) / 2, dy = y + (size - d) / 2 + d * OPTICAL_DROP;
		g2.drawImage(img, (int) Math.round(dx), (int) Math.round(dy), (int) Math.round(d), (int) Math.round(d), null);
	}

	static Image of(SpiritStage stage) {
		return CACHE.computeIfAbsent(stage.getImage(), f -> {
			try {
				return javax.imageio.ImageIO.read(AppPath.file("icons/spirit", f));
			} catch (Exception e) {
				return null;
			}
		});
	}
}
