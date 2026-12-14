import java.awt.*;
import javax.swing.*;

// 스크롤 안의 내용 폭을 화면 폭에 맞춘다 (가로로 넘치지 않게)
class ScrollPanel extends JPanel implements Scrollable {
	public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
	public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
	public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 64; }
	public boolean getScrollableTracksViewportWidth() { return true; }
	public boolean getScrollableTracksViewportHeight() { return false; }

	// 맨 위·맨 아래를 넘어 당긴 거리. 스크롤 위치는 끝에 둔 채 내용만 이만큼 밀어서 그린다 (+면 아래로, -면 위로)
	private int overscroll = 0;

	void setOverscroll(int o) {
		if (o != overscroll) {
			overscroll = o;
			repaint();
		}
	}

	int getOverscroll() { return overscroll; }

	@Override
	public void paint(Graphics g) {
		if (overscroll == 0) {
			super.paint(g);
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		Rectangle clip = g2.getClipBounds();
		if (clip == null) clip = new Rectangle(0, 0, getWidth(), getHeight());
		g2.setColor(overscroll < 0 && getParent() instanceof JViewport viewport
				? viewport.getBackground() : getBackground());
		g2.fill(clip);                 // 밀려서 드러난 빈 곳은 바탕색으로
		g2.translate(0, overscroll);
		super.paint(g2);
		g2.dispose();
	}
}
