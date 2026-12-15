import java.awt.*;
import javax.swing.*;

// 홈 오른쪽 위의 내 정령: 동그란 칸 안에 지금 단계의 정령 그림을 그린다
class SpiritAvatar extends JComponent {
	private final AppState state;
	private Hover hover;
	private boolean floating;

	void floatOnSky() { floating = true; }
	private final SpiritStage displayed;

	static SpiritAvatar home(AppState state) {
		return new SpiritAvatar(state, 72, null);
	}

	SpiritAvatar(AppState state, int size, SpiritStage displayed) {
		this.displayed = displayed;
		this.state = state;
		SpiritMotion.animate(this);
		Dimension d = new Dimension(size, size);
		setPreferredSize(d);
		setMinimumSize(d);
		setMaximumSize(d);
	}

	void enableHover() {
		hover = Hover.track(this, this);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		int s = Math.min(getWidth(), getHeight());
		if (floating) {
			double zoom = 1 + (hover == null ? 0 : .045 * hover.value());
			g2.translate((getWidth()-s*zoom)/2, (getHeight()-s*zoom)/2);
			g2.scale(zoom,zoom);
			SpiritMotion.draw(g2, displayed, 0, s, .8);
			g2.dispose();
			return;
		}
		g2.setPaint(new GradientPaint(0, 0, new Color(52, 50, 96), 0, s, new Color(30, 34, 66)));
		g2.fillOval(0, 0, s - 1, s - 1);
		g2.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, s, s));
		// 홈은 현재 단계의 정령과 궤도까지 중심을 기준으로 함께 확대한다.
		if (displayed == null) {
			Graphics2D spirit = (Graphics2D) g2.create();
			int extra = Math.round(s * .06f);
			spirit.translate(-extra, -extra);
			SpiritMotion.draw(spirit, state.progress().getStage(), 0, s + 2 * extra, .8);
			spirit.dispose();
		} else {
			SpiritMotion.draw(g2, displayed, 0, s, .8);
		}
		if (hover != null && hover.value() > 0) {
			float light = Math.min(1f, hover.value());
			float press = Math.max(0f, hover.value() - 1f);
			g2.setColor(new Color(255, 216, 153, Math.round(26 * light)));
			g2.fillOval(0, 0, s - 1, s - 1);
			g2.setColor(new Color(10, 12, 30, Math.round(65 * press)));
			g2.fillOval(0, 0, s - 1, s - 1);
			g2.setStroke(new BasicStroke(1.6f));
			g2.setColor(new Color(255, 196, 105, Math.round(230 * light)));
			g2.drawOval(1, 1, s - 3, s - 3);
		}
		g2.dispose();
	}
}
