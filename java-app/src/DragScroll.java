import java.awt.*;
import javax.swing.*;

// 휴대폰처럼 마우스를 누른 채 위아래로 끌면 화면이 스크롤된다.
// 카드 위에서 끌어도 되도록 앱 전체의 마우스 동작을 한곳에서 받는다. 6px 넘게 움직여야 스크롤로 본다.
// 맨 위·맨 아래에서 더 끌면 고무줄처럼 조금만 따라오고, 놓으면 살짝 튕기며 제자리로 돌아온다
class DragScroll implements java.awt.event.AWTEventListener {
	// 앱 전체의 마우스 누르기·끌기·떼기를 받도록 한 번만 등록한다
	static void enable() {
		Toolkit.getDefaultToolkit().addAWTEventListener(new DragScroll(), AWTEvent.MOUSE_WHEEL_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
	}

	private static Timer reveal;
	private static int request;

	private static void cancelReveal() {
		request++;
		if (reveal != null) reveal.stop();
		reveal = null;
	}

	// 펼친 뒤 실제 배치가 끝나면 제목을 남겨 두고 아래로 잘린 만큼만 이동한다.
	static void revealOpened(JComponent heading, JComponent end, boolean open) {
		cancelReveal();
		if (!open) return;
		int id = request;
		SwingUtilities.invokeLater(() -> {
			if (request != id || !end.isShowing()) return;
			JViewport v = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, end);
			if (v == null) return;
			v.validate();
			Component view = v.getView();
			int top = SwingUtilities.convertPoint(heading,0,0,view).y;
			int bottom = SwingUtilities.convertPoint(end,0,end.getHeight(),view).y;
			int start = v.getViewPosition().y;
			int height = v.getExtentSize().height;
			if (bottom <= start + height) return;
			int goal = Math.min(Math.min(bottom - height + 8, top - 12), view.getHeight() - height);
			if (goal <= start) return;
			long began = System.nanoTime();
			reveal = new Timer(15, e -> {
				if (id != request || !end.isShowing() || v.getView() != view) {
					((Timer)e.getSource()).stop();
					return;
				}
				double t = Math.min(1, (System.nanoTime()-began)/250000000.0);
				int y = start + (int)Math.round((goal-start)*t*t*(3-2*t));
				v.setViewPosition(new Point(v.getViewPosition().x,y));
				if (t >= 1) cancelReveal();
			});
			reveal.start();
		});
	}

	private JViewport viewport;
	private Point start, viewStart;
	private boolean dragging;
	private Timer bounce, fling;
	// 최근 끈 위치 기록 (시각 ms, 화면 y). 손을 뗄 때 속도를 계산하는 데 쓴다
	private final java.util.ArrayDeque<long[]> samples = new java.util.ArrayDeque<>();

	// 끝을 넘어 끈 거리 d만큼 실제로는 덜 움직인다 (최대 약 90px)
	private int rubber(int d) {
		return (int) Math.round(90 * (1 - 1 / (d / 200.0 + 1)));
	}

	@Override
	public void eventDispatched(AWTEvent ev) {
		if (!(ev instanceof java.awt.event.MouseEvent)) return;
		java.awt.event.MouseEvent e = (java.awt.event.MouseEvent) ev;
		if (e.getID() == java.awt.event.MouseEvent.MOUSE_PRESSED ||
				e.getID() == java.awt.event.MouseEvent.MOUSE_WHEEL) cancelReveal();
		switch (e.getID()) {
			case java.awt.event.MouseEvent.MOUSE_PRESSED:
				// 바탕처럼 마우스 반응이 없는 곳을 누르면 창이 이벤트를 받으므로, 누른 자리의 가장 안쪽 부품을 직접 찾는다
				Component hit = SwingUtilities.getDeepestComponentAt(e.getComponent(), e.getX(), e.getY());
				if (hit == null) hit = e.getComponent();
				JScrollPane sp = hit instanceof JScrollPane ? (JScrollPane) hit
						: (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, hit);
				if (sp == null) { viewport = null; return; }
				if (bounce != null) bounce.stop();
				if (fling != null) fling.stop();
				// 분류처럼 자체 이동 영역에서 시작한 드래그는 바깥 목록을 당기지 않는다.
				JViewport inner = hit instanceof JViewport v ? v
						: (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, hit);
				if (inner != null && inner != sp.getViewport()) {
					setOver(sp.getViewport(), 0);
					viewport = null;
					dragging = false;
					return;
				}
				viewport = sp.getViewport();
				samples.clear();
				start = e.getLocationOnScreen();
				viewStart = viewport.getViewPosition();
				viewStart.y = Math.max(0, Math.min(maxY(viewport), viewStart.y));
				setOver(viewport, 0);
				dragging = false;
				break;
			case java.awt.event.MouseEvent.MOUSE_DRAGGED:
				if (viewport == null) return;
				int dy = e.getYOnScreen() - start.y;
				if (!dragging && Math.abs(dy) < 6) return;
				dragging = true;
				samples.addLast(new long[] {e.getWhen(), e.getYOnScreen()});
				while (samples.size() > 2 && e.getWhen() - samples.peekFirst()[0] > 100) samples.pollFirst();
				int max = maxY(viewport);
				int raw = viewStart.y - dy;
				// 스크롤 위치는 0~max 안에 두고, 넘친 만큼은 내용을 밀어 그려서 고무줄처럼 보이게 한다
				viewport.setViewPosition(new Point(viewStart.x, Math.max(0, Math.min(max, raw))));
				if (raw < 0) setOver(viewport, rubber(-raw));
				else if (raw > max) setOver(viewport, -rubber(raw - max));
				else setOver(viewport, 0);
				break;
			case java.awt.event.MouseEvent.MOUSE_RELEASED:
				if (viewport != null && dragging) {
					// 이미 끝을 넘어 당긴 상태면 튕겨 돌아오고, 아니면 끈 속도로 계속 미끄러진다
					if (overOf(viewport) != 0) springBack(viewport);
					else startFling(viewport, releaseVelocity(e.getWhen()));
				}
				viewport = null;
				break;
		}
	}

	// 손을 떼기 직전 0.1초 동안의 속도 (px/ms). 손가락이 아래로 움직이면 +
	private double releaseVelocity(long now) {
		if (samples.size() < 2 || now - samples.peekLast()[0] > 80) return 0;   // 멈췄다가 떼면 미끄러지지 않음
		long[] a = samples.peekFirst(), b = samples.peekLast();
		long dt = Math.max(1, b[0] - a[0]);
		return (double) (b[1] - a[1]) / dt;
	}

	// 관성 스크롤: 속도에 마찰을 곱해 점점 느려지게 한다. 끝에 부딪히면 남은 속도만큼 살짝 튕긴다
	private void startFling(JViewport v, double fingerV) {
		double v0 = -fingerV;                      // 화면 위치는 손가락과 반대로 움직인다
		if (Math.abs(v0) < 0.25) return;
		final double[] vel = {Math.max(-6, Math.min(6, v0))};
		final double[] pos = {v.getViewPosition().y};
		final long[] last = {System.currentTimeMillis()};
		fling = new Timer(12, null);
		fling.addActionListener(ev -> {
			long now = System.currentTimeMillis();
			double dt = Math.max(1, now - last[0]);
			last[0] = now;
			pos[0] += vel[0] * dt;
			vel[0] *= Math.pow(0.9965, dt);          // 1ms마다 0.35%씩 느려진다
			int max = maxY(v);
			if (pos[0] < 0 || pos[0] > max) {
				int edge = pos[0] < 0 ? 0 : max;
				v.setViewPosition(new Point(v.getViewPosition().x, edge));
				int kick = (int) Math.min(70, Math.abs(vel[0]) * 28);
				setOver(v, pos[0] < 0 ? kick : -kick);
				fling.stop();
				springBack(v);
				return;
			}
			v.setViewPosition(new Point(v.getViewPosition().x, (int) Math.round(pos[0])));
			if (Math.abs(vel[0]) < 0.02) fling.stop();
		});
		fling.start();
	}

	private int overOf(JViewport v) {
		return v.getView() instanceof ScrollPanel ? ((ScrollPanel) v.getView()).getOverscroll() : 0;
	}

	private int maxY(JViewport v) {
		return Math.max(0, v.getView().getHeight() - v.getHeight());
	}

	private void setOver(JViewport v, int o) {
		if (v.getView() instanceof ScrollPanel) ((ScrollPanel) v.getView()).setOverscroll(o);
	}

	// 밀려 있던 만큼을 0.32초 동안 되돌린다. 살짝 지나쳤다가 멈춰서 튕기는 느낌을 준다
	private void springBack(JViewport v) {
		if (!(v.getView() instanceof ScrollPanel)) return;
		ScrollPanel view = (ScrollPanel) v.getView();
		int from = view.getOverscroll();
		if (from == 0) return;
		long t0 = System.currentTimeMillis();
		bounce = new Timer(15, null);
		bounce.addActionListener(ev -> {
			double t = Math.min(1, (System.currentTimeMillis() - t0) / 320.0);
			double c = 1.4, k = 1 + (c + 1) * Math.pow(t - 1, 3) + c * Math.pow(t - 1, 2);   // easeOutBack
			view.setOverscroll((int) Math.round(from * (1 - k)));
			if (t >= 1) { view.setOverscroll(0); bounce.stop(); }
		});
		bounce.start();
	}
}
