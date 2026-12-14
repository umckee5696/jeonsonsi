import java.awt.*;
import javax.swing.*;

class MotionButton extends JButton {
	private final Hover hover = Hover.track(this, this);
	private boolean outline;
	MotionButton() { super(); }
	MotionButton(String text) { super(text); }
	MotionButton(String text, Icon icon) { super(text, icon); }

	void outlineOnHover() { outline = true; }

	@Override public void paint(Graphics g) {
		super.paint(g);
		if (!isEnabled() || hover.value() == 0) return;
		Graphics2D ctx = (Graphics2D)g.create();
		ctx.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int w = getWidth(), h = getHeight(), arc = w == h ? h : 14;
		float v = hover.value();
		ctx.setColor(new Color(222, 99, 0, Math.round(24 * v)));
		ctx.fillRoundRect(0, 0, w, h, arc, arc);
		if (outline) {
			ctx.setColor(new Color(238, 118, 24, Math.min(255, Math.round(210 * v))));
			ctx.drawRect(0, 0, w-1, h-1);
		}
		if (getModel().isArmed() && getModel().isPressed()) {
			ctx.setColor(new Color(25,31,40,32));
			ctx.fillRoundRect(1, 1, w-2, h-2, arc, arc);
		}
		ctx.dispose();
	}
}
