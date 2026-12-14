import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;

// 갤럭시 하단 내비게이션 바: 최근 앱 / 홈 / 뒤로
class NavBar extends JComponent {
	private final Runnable onHome, onBack;
    private boolean dark;
	final JButton demo = new MotionButton("시연") {
		@Override protected void paintComponent(Graphics graphics) {
			Graphics2D g = (Graphics2D)graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(dark ? new Color(46,60,79) : Style.BRAND_SOFT);
			g.fillRoundRect(0,0,getWidth(),getHeight(),24,24);
			g.dispose();
			super.paintComponent(graphics);
		}
	};

	@Override public void doLayout() {
		demo.setBounds(getWidth()-50, (getHeight()-28)/2, 42, 28);
	}
    void setDark(boolean dark) {
        this.dark=dark;
        demo.setForeground(dark ? Color.WHITE : new Color(159,66,0));
        repaint();
    }

	NavBar(Runnable onHome, Runnable onBack) {
		demo.setVisible(false);
		demo.setContentAreaFilled(false);
		demo.setBorder(BorderFactory.createEmptyBorder());
		demo.setFont(Style.font(12,true));
		add(demo);
		this.onHome = onHome;
		this.onBack = onBack;
		setPreferredSize(new Dimension(360, 48));
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) {
				int third = getWidth() / 3;
				if (e.getX() >= third && e.getX() < third * 2) onHome.run();
				else if (e.getX() >= third * 2) onBack.run();
			}
		});
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(dark ? MapScreen.NIGHT_TOP : Color.WHITE);
		g2.fillRect(0, 0, getWidth(), getHeight());
		g2.setColor(dark ? new Color(177,195,216) : new Color(90, 94, 98));
		g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		int cy = getHeight() / 2, third = getWidth() / 3;
		// 최근 앱: 세로줄 세 개
		int x1 = third / 2;
		for (int i = -1; i <= 1; i++)
			g2.drawLine(x1 + i * 6, cy - 7, x1 + i * 6, cy + 7);
		// 홈: 둥근 네모
		int x2 = third + third / 2;
		g2.drawRoundRect(x2 - 8, cy - 8, 16, 16, 7, 7);
		// 뒤로: 왼쪽 꺾쇠
		int x3 = third * 2 + third / 2 - (demo.isVisible() ? 18 : 0);
		g2.drawLine(x3 + 4, cy - 8, x3 - 4, cy);
		g2.drawLine(x3 - 4, cy, x3 + 4, cy + 8);
		g2.dispose();
	}
}
