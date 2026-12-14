import java.awt.*;
import javax.swing.*;

// 단점 항목 아이콘 칸: icons/items 의 입체 그림(Thiings, 출처는 icons/CREDITS.txt)을 연한 칸 위에 그린다.
// 그림 파일이 없으면 항목 이름에 맞는 선 그림을 40×40 격자에 직접 그린다
class IconTile extends JComponent {
	// 항목 이름 → 그림 파일 이름
	private static final java.util.Map<String, String> FILES = new java.util.HashMap<>();
	private static final java.util.Map<String, Image> CACHE = new java.util.HashMap<>();
	static {
		String[][] m = {
			{"웨이팅", "clock"}, {"가격", "wallet"}, {"소음", "megaphone"}, {"위생", "spray"}, {"좌석", "chair"},
			{"음식량", "bowl"}, {"배달 지연", "rider"}, {"음식 식음", "snowflake"}, {"포장 불량", "crushedbox"}, {"포장", "crushedbox"},
			{"최소 주문 금액", "receipt"}, {"위치", "mappin"}, {"영업", "calendar"}, {"맛", "thumbdown"},
			{"서비스", "bell"}, {"특이점", "bulb"}, {"가게", "store"}
		};
		for (String[] p : m) FILES.put(p[0], p[1]);
	}

	private static Image picture(String kind) {
		if (!FILES.containsKey(kind)) return null;
		return CACHE.computeIfAbsent(kind, k -> {
			try {
				return javax.imageio.ImageIO.read(AppPath.file("icons/items", FILES.get(k) + ".png"));
			} catch (java.io.IOException e) {
				return null;
			}
		});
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
		Image pic = picture(kind);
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
