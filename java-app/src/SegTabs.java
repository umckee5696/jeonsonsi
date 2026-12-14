import java.awt.*;
import javax.swing.*;

// [방문 리뷰 | 배달 리뷰] 탭 묶음: 흰 네모를 여기서 그리고, 고른 쪽으로 미끄러지듯 옮긴다
class SegTabs extends JPanel {
	private static final int DURATION = 220;   // 이동 시간(ms)
	private double pos = 0;                    // 흰 네모 위치 (0이면 왼쪽, 1이면 오른쪽)
	private Timer timer;

	SegTabs() {
		setOpaque(false);
		setAlignmentX(LEFT_ALIGNMENT);
		setLayout(new GridLayout(1, 2, 4, 0));
		setBorder(new javax.swing.border.EmptyBorder(4, 4, 4, 4));
	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	// 애니메이션 없이 바로 옮긴다 (다른 식당을 열 때)
	void jumpTo(int index) {
		if (timer != null) timer.stop();
		pos = index;
		repaint();
	}

	// 지금 위치에서 고른 쪽으로 점점 느려지며 옮긴다
	void slideTo(int index) {
		if (timer != null) timer.stop();
		double from = pos;
		long start = System.currentTimeMillis();
		timer = new Timer(12, null);
		timer.addActionListener(e -> {
			double t = Math.min(1, (System.currentTimeMillis() - start) / (double) DURATION);
			double eased = 1 - Math.pow(1 - t, 3);
			pos = from + (index - from) * eased;
			repaint();
			if (t >= 1) timer.stop();
		});
		timer.start();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(new Color(255, 236, 218));
		g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
		Insets in = getInsets();
		int gap = 4, w = (getWidth() - in.left - in.right - gap) / 2, h = getHeight() - in.top - in.bottom;
		int x = in.left + (int) Math.round(pos * (w + gap));
		g2.setColor(new Color(0, 0, 0, 18));
		g2.fillRoundRect(x, in.top + 1, w, h, 12, 12);
		g2.setColor(Color.WHITE);
		g2.fillRoundRect(x, in.top, w, h - 1, 12, 12);
		g2.dispose();
	}
}
