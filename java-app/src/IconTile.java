import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

// 항목별 그림을 한 번 읽고 재사용한다. 파일이 없으면 선 그림으로 표시한다.
class IconTile extends JComponent {
	private static final java.util.Map<String, Image> CACHE = new java.util.HashMap<>();
	static {
		String[] labels = {
			"웨이팅", "가격", "소음", "위생",
			"좌석", "음식량", "배달 지연", "음식 식음",
			"포장 불량", "최소 주문 금액", "위치", "영업",
			"맛", "서비스", "특이점", "가게"
		};
		try {
			BufferedImage sheet = javax.imageio.ImageIO.read(AppPath.file("icons/review-atlas.png"));
			if (sheet != null && sheet.getWidth() == 1254 && sheet.getHeight() == 1254) {
				int[] x = {8, 317, 624, 933};
				int[] y = {8, 318, 625, 940};
				for (int i = 0; i < labels.length; i++)
					if (!labels[i].equals("맛") && !labels[i].equals("음식량"))
						CACHE.put(labels[i], sheet.getSubimage(x[i%4], y[i/4], 307, 307));
				CACHE.put("포장", CACHE.get("포장 불량"));
			}
		} catch (java.io.IOException ignored) {}
		try {
			BufferedImage pair = javax.imageio.ImageIO.read(AppPath.file("icons/service-cleanliness.png"));
			if (pair != null && pair.getWidth() == 1774 && pair.getHeight() == 887) {
				// 직원의 손끝이 중앙선을 넘어가므로 두 그림 사이의 여백에서 나눈다.
				CACHE.put("서비스", pair.getSubimage(0, 0, 926, 887));
				CACHE.put("위생", pair.getSubimage(926, 30, 848, 848));
			}
		} catch (java.io.IOException ignored) {}
		loadSingle("소음", "noise.png");
		loadSingle("맛", "taste.png");
		loadSingle("음식량", "portion.png");
	}

	private static void loadSingle(String label, String name) {
		try {
			BufferedImage image = javax.imageio.ImageIO.read(AppPath.file("icons", name));
			if (image != null) CACHE.put(label, image);
		} catch (java.io.IOException ignored) {}
	}

	private final String kind;
	private final Color bg, fg;

	IconTile(String kind, Color bg, Color fg, int size) {
		this.kind = kind;
		this.bg = bg;
		this.fg = fg;
		Dimension d = new Dimension(size, size);
		setPreferredSize(d);
		setMinimumSize(d);
		setMaximumSize(d);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		int s = Math.min(getWidth(), getHeight());
		g2.setColor(bg);
		g2.fillRoundRect(0, 0, s, s, 14, 14);
		Image pic = CACHE.get(kind);
		if (pic != null) {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			int pad = s * 12 / 100;
			g2.drawImage(pic, pad, pad, s - pad * 2, s - pad * 2, null);
			g2.dispose();
			return;
		}
		g2.scale(s / 40.0, s / 40.0);
		g2.setColor(fg);
		g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		switch (kind) {
			case "웨이팅":      // 시계
				g2.drawOval(10, 10, 20, 20);
				g2.drawLine(20, 20, 20, 14);
				g2.drawLine(20, 20, 25, 23);
				break;
			case "좌석":        // 의자
				g2.drawLine(14, 9, 14, 31);
				g2.drawLine(14, 21, 27, 21);
				g2.drawLine(27, 21, 27, 31);
				g2.drawLine(14, 9, 18, 9);
				break;
			case "소음":        // 스피커와 소리 물결
				g2.drawPolygon(new int[] { 9, 14, 20, 20, 14, 9 }, new int[] { 16, 16, 11, 29, 24, 24 }, 6);
				g2.drawArc(17, 15, 9, 10, -50, 100);
				g2.drawArc(17, 11, 15, 18, -50, 100);
				break;
			case "위치":        // 지도 핀
				g2.drawOval(13, 8, 14, 14);
				g2.drawLine(14, 18, 20, 32);
				g2.drawLine(26, 18, 20, 32);
				g2.fillOval(18, 13, 4, 4);
				break;
			case "영업":        // 달력
				g2.drawRoundRect(10, 11, 20, 19, 4, 4);
				g2.drawLine(10, 17, 30, 17);
				g2.drawLine(15, 8, 15, 13);
				g2.drawLine(25, 8, 25, 13);
				break;
			case "가격":
			case "최소 주문 금액": // 동전에 원화 표시
				g2.drawOval(10, 10, 20, 20);
				g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
				FontMetrics fm = g2.getFontMetrics();
				g2.drawString("₩", 20 - fm.stringWidth("₩") / 2, 20 + fm.getAscent() / 2 - 2);
				break;
			case "음식량":      // 김이 나는 그릇
				g2.drawArc(9, 9, 22, 22, 180, 180);
				g2.drawLine(9, 20, 31, 20);
				g2.drawLine(16, 9, 16, 15);
				g2.drawLine(20, 8, 20, 15);
				g2.drawLine(24, 9, 24, 15);
				break;
			case "맛":          // 숟가락과 포크
				g2.drawOval(12, 8, 6, 9);
				g2.drawLine(15, 17, 15, 32);
				g2.drawLine(24, 8, 24, 14);
				g2.drawLine(28, 8, 28, 14);
				g2.drawArc(24, 10, 4, 6, 180, 180);
				g2.drawLine(26, 16, 26, 32);
				break;
			case "위생":        // 물방울
				g2.drawLine(20, 8, 13, 21);
				g2.drawLine(20, 8, 27, 21);
				g2.drawArc(13, 16, 14, 15, 180, 180);
				break;
			case "서비스":      // 호출 벨
				g2.drawArc(11, 14, 18, 16, 0, 180);
				g2.drawLine(9, 22, 31, 22);
				g2.drawLine(9, 26, 31, 26);
				g2.fillOval(18, 10, 4, 4);
				break;
			case "배달 지연":   // 모래시계
				g2.drawLine(12, 9, 28, 9);
				g2.drawLine(12, 31, 28, 31);
				g2.drawLine(14, 9, 26, 31);
				g2.drawLine(26, 9, 14, 31);
				break;
			case "음식 식음":   // 온도계
				g2.drawRoundRect(17, 7, 6, 18, 6, 6);
				g2.fillOval(14, 22, 12, 12);
				break;
			case "포장 불량":   // 상자
				g2.drawRect(10, 15, 20, 15);
				g2.drawPolygon(new int[] { 10, 14, 26, 30 }, new int[] { 15, 9, 9, 15 }, 4);
				g2.drawLine(20, 9, 20, 15);
				break;
			default:            // 특이점: 안내 표시(i)
				g2.drawOval(10, 10, 20, 20);
				g2.fillOval(18, 13, 4, 4);
				g2.drawLine(20, 19, 20, 26);
		}
		g2.dispose();
	}
}
