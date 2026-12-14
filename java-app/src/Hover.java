import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

// 현재 값에서 다시 시작해 빠르게 드나들어도 색이나 각도가 튀지 않는다.
final class Hover {
	private final JComponent view;
	private final Timer timer = new Timer(15, e -> tick());
	private long start;
	private float from, target, value;

	Hover(JComponent view, float initial) {
		this.view = view;
		target = value = initial;
	}

	void to(float next) {
		if (next == target) return;
		from = value;
		target = next;
		start = System.nanoTime();
		timer.restart();
	}

	private void tick() {
		float t = Math.min(1f, (System.nanoTime() - start) / 150000000f);
		value = from + (target - from) * t * (2 - t);
		if (t >= 1 || !view.isShowing()) {
			timer.stop();
			value = target;
		}
		view.repaint();
	}

	float value() { return value; }

	static Hover track(JComponent trigger, JComponent view) {
		Hover h = new Hover(view, 0);
		if (trigger instanceof AbstractButton b) {
			b.setRolloverEnabled(true);
			b.addChangeListener(e -> {
				ButtonModel m = b.getModel();
				h.to(!m.isEnabled() ? 0 : m.isPressed() && m.isArmed() ? 2 : m.isRollover() ? 1 : 0);
			});
		} else {
			trigger.addMouseListener(new MouseAdapter() {
				public void mouseEntered(MouseEvent e) { h.to(1); }
				public void mouseExited(MouseEvent e) { h.to(0); }
				public void mousePressed(MouseEvent e) { h.to(2); }
				public void mouseReleased(MouseEvent e) { h.to(trigger.contains(e.getPoint()) ? 1 : 0); }
			});
		}
		trigger.addHierarchyListener(e -> {
			if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !trigger.isShowing()) {
				h.timer.stop();
				h.value = h.target = 0;
				if (trigger instanceof AbstractButton b) b.getModel().setRollover(false);
			}
		});
		return h;
	}

	Color tint(Color base) {
		float a = value * .105f;
		return new Color(Math.round(base.getRed()*(1-a)+245*a),
				Math.round(base.getGreen()*(1-a)+110*a), Math.round(base.getBlue()*(1-a)), base.getAlpha());
	}
}
