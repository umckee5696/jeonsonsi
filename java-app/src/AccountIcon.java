import java.awt.*;
import javax.swing.*;

// 계정 아이콘: 동그란 칸 안에 사람 그림. 그림이 없으면 머리와 어깨를 직접 그린다
class AccountIcon extends JComponent {
	private final Color bg, fg;
	private final Image image;

	AccountIcon(Color bg, Color fg, int size, Image image) {
		this.bg = bg;
		this.fg = fg;
		this.image = image;
		Dimension d = new Dimension(size, size);
		setPreferredSize(d);
		setMinimumSize(d);
		setMaximumSize(d);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		setToolTipText("계정");
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int s = Math.min(getWidth(), getHeight());
		// 정사각형에 꼭짓점만 둥글게 + 위아래로 살짝 밝기가 다른 바탕
		java.awt.geom.RoundRectangle2D.Float shape = new java.awt.geom.RoundRectangle2D.Float(0, 0, s, s, s * 0.34f, s * 0.34f);
		Color top = new Color(Math.min(255, bg.getRed() + 22), Math.min(255, bg.getGreen() + 18), Math.min(255, bg.getBlue() + 12));
		g2.setPaint(new GradientPaint(0, 0, top, 0, s, bg));
		g2.fill(shape);
		if (image != null) {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g2.setClip(shape);
			int pad = s * 8 / 100;
			g2.drawImage(image, pad, pad, s - pad * 2, s - pad * 2, null);
			g2.dispose();
			return;
		}
		g2.setClip(shape);
		g2.setColor(fg);
		int head = s * 36 / 100;
		g2.fillOval((s - head) / 2, s * 20 / 100, head, head);
		int body = s * 74 / 100;
		g2.fillOval((s - body) / 2, s * 63 / 100, body, body);
		g2.dispose();
	}

}
