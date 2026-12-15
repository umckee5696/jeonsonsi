import java.awt.*;
import java.util.Map;
import java.util.function.BiFunction;
import javax.swing.*;

// 두 출처 모두 정렬된 첫 두 항목을 보여 주고 나머지는 한 번에 펼친다.
final class ReviewTopics {
	static void addTo(JPanel parent, Map<String,Integer> counts,
			BiFunction<String,Integer,JComponent> makeRow) {
		JPanel extra = new JPanel();
		extra.setLayout(new BoxLayout(extra, BoxLayout.Y_AXIS));
		extra.setAlignmentX(Component.LEFT_ALIGNMENT);
		extra.setOpaque(false);
		int index = 0;
		for (Map.Entry<String, Integer> entry : counts.entrySet()) {
			JPanel target = index < 2 ? parent : extra;
			if (index++ > 0) target.add(Style.divider());
			target.add(makeRow.apply(entry.getKey(),entry.getValue()));
		}
		if (index <= 2) return;
		String label = "나머지 " + (index-2) + "개 항목 보기";
		MotionButton toggle = new MotionButton(label);
		toggle.setHorizontalTextPosition(SwingConstants.LEFT);
		toggle.setIcon(new Icon() {
			public int getIconWidth() { return 16; }
			public int getIconHeight() { return 16; }
			public void paintIcon(Component c, Graphics graphics, int x, int y) {
				Graphics2D g = (Graphics2D)graphics.create();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.translate(x+8,y+8);
				if (extra.isVisible()) g.rotate(Math.PI);
				g.setColor(Style.SUB);
				g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.drawPolyline(new int[]{-4,0,4},new int[]{-2,2,-2},3);
				g.dispose();
			}
		});
		toggle.setFont(Style.font(13,true));
		toggle.setForeground(Style.SUB);
		toggle.setContentAreaFilled(false);
		toggle.setBorder(BorderFactory.createEmptyBorder());
		toggle.setPreferredSize(new Dimension(200,34));
		toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE,34));
		toggle.setAlignmentX(Component.LEFT_ALIGNMENT);
		toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		extra.setVisible(false);
		parent.add(extra);
		parent.add(toggle);
		toggle.addActionListener(e -> {
			boolean open = !extra.isVisible();
			extra.setVisible(open);
			toggle.setText(open ? "항목 접기" : label);
			parent.revalidate();
			parent.repaint();
			DragScroll.revealOpened(extra, toggle, open);
			if (!open) SwingUtilities.invokeLater(() -> {
				if (!extra.isVisible() && toggle.isShowing())
					toggle.scrollRectToVisible(new Rectangle(0,0,toggle.getWidth(),toggle.getHeight()));
			});
		});
	}
}
