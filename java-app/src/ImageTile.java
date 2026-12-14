import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

// 음식 사진 칸: 사진을 칸에 꽉 채우고 모서리를 둥글게 깎는다 (사진 출처는 icons/CREDITS.txt)
class ImageTile extends JComponent {
	private final Image image;
	private final Color bg;

	ImageTile(Image image, Color bg, int size) {
		this.image = image;
		this.bg = bg;
		Dimension d = new Dimension(size, size);
		setPreferredSize(d);
		setMinimumSize(d);
		setMaximumSize(d);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		int s = Math.min(getWidth(), getHeight());
		// 화면 배율만큼 큰 그림판에 둥근 모양을 먼저 칠하고, 그 안에만 사진을 그려 모서리를 매끈하게 한다
		double scale = g2.getTransform().getScaleX();
		int px = (int) Math.ceil(s * scale), r = (int) Math.round(16 * scale);
		BufferedImage buf = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB);
		Graphics2D b = buf.createGraphics();
		b.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		b.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		b.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		b.setColor(bg);
		b.fillRoundRect(0, 0, px, px, r, r);
		b.setComposite(AlphaComposite.SrcAtop);
		b.drawImage(image, 0, 0, px, px, null);
		b.dispose();
		g2.drawImage(buf, 0, 0, s, s, null);
		g2.dispose();
	}
}
