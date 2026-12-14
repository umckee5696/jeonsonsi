import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 리뷰 전체 화면: 단점 하나에 해당하는 리뷰를 모두 형광펜과 함께 보여 준다
public class ReviewScreen extends JPanel {
	private AppFrame app;
	private JPanel reviewBox = new ScrollPanel();
	private JLabel reviewTitle = new JLabel(" ", SwingConstants.CENTER);

	ReviewScreen(AppFrame app) {
		this.app = app;
		setLayout(new BorderLayout());
		setBackground(Style.BG);
		JPanel bar = new JPanel(new BorderLayout());
		bar.setBackground(Style.BG);
		bar.setBorder(new EmptyBorder(6, 16, 8, 16));
		JButton back = Style.circleButton("back");
		back.setToolTipText("상세로");
		back.addActionListener(e -> app.showScreen("detail"));
		reviewTitle.setFont(Style.font(17, true));
		reviewTitle.setForeground(Style.INK);
		bar.add(back, BorderLayout.WEST);
		bar.add(reviewTitle, BorderLayout.CENTER);
		JPanel spacer = new JPanel();
		spacer.setOpaque(false);
		spacer.setPreferredSize(new Dimension(38, 38));
		bar.add(spacer, BorderLayout.EAST);
		add(bar, BorderLayout.NORTH);

		reviewBox.setLayout(new BoxLayout(reviewBox, BoxLayout.Y_AXIS));
		reviewBox.setBackground(Style.BG);
		reviewBox.setBorder(new EmptyBorder(8, 16, 20, 16));
		add(Style.scroll(reviewBox), BorderLayout.CENTER);
	}

	// 어느 식당, 방문/배달, 어떤 단점인지 받아서 리뷰를 채운다
	void showReviews(Restaurant r, String kind, Weakness w) {
		Level level = w.getLevel();
		reviewTitle.setText(w.getName() + " 리뷰 " + w.getQuotes().size() + "건");
		reviewBox.removeAll();

		JPanel head = new JPanel(new BorderLayout(12, 0));
		head.setOpaque(false);
		head.setAlignmentX(LEFT_ALIGNMENT);
		head.add(new IconTile(w.getName(), Style.BG, level.getColor(), 46), BorderLayout.WEST);
		JPanel ht = new JPanel();
		ht.setLayout(new BoxLayout(ht, BoxLayout.Y_AXIS));
		ht.setOpaque(false);
		ht.add(Style.text(r.getName() + " · " + kind, 13, false, Style.SUB));
		ht.add(new Pill(level.getText(), level.getColor(), level.getSoft(), Style.font(11, true)));
		head.add(ht, BorderLayout.CENTER);
		head.setMaximumSize(new Dimension(Integer.MAX_VALUE, head.getPreferredSize().height));
		reviewBox.add(head);
		reviewBox.add(Box.createVerticalStrut(10));
		reviewBox.add(Style.wrap("형광펜은 '" + w.getName() + "' 불편으로 분류된 부분이에요. 최신 리뷰부터 보여 줘요.", 12, false, Style.SUB));
		reviewBox.add(Box.createVerticalStrut(10));

		for (Quote q : w.getQuotes()) {
			RoundPanel c = new RoundPanel(Color.WHITE, 18, true);
			c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
			c.setBorder(new EmptyBorder(14, 16, 17, 16));
			c.add(new ReviewItem(q));
			reviewBox.add(c);
			reviewBox.add(Box.createVerticalStrut(10));
		}

		reviewBox.revalidate();
		reviewBox.repaint();
		SwingUtilities.invokeLater(() -> {
			reviewBox.revalidate();
			((JViewport) reviewBox.getParent()).setViewPosition(new Point(0, 0));
		});
	}
}
