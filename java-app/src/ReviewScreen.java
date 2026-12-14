import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 리뷰 전체 화면: 불편 항목 하나에 해당하는 외부 리뷰를 모두 형광펜과 함께 보여 준다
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
		back.addActionListener(e -> app.goBack());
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

	// 어느 식당의 어떤 불편 항목인지 받아서 그 항목을 언급한 외부 리뷰를 모두 보여 준다
	void showReviews(Restaurant r, String item) {
		java.util.ArrayList<Quote> quotes = r.quotesFor(item);
		reviewTitle.setText(item + " 리뷰 " + quotes.size() + "건");
		reviewBox.removeAll();

		JPanel head = new JPanel(new BorderLayout(12, 0));
		head.setOpaque(false);
		head.setAlignmentX(LEFT_ALIGNMENT);
		head.add(new IconTile(item, Color.WHITE, Style.BRAND, 46), BorderLayout.WEST);
		JPanel ht = new JPanel();
		ht.setLayout(new BoxLayout(ht, BoxLayout.Y_AXIS));
		ht.setOpaque(false);
		ht.add(Style.text(r.getName(), 15, true, Style.INK));
		ht.add(Style.text("분석한 " + r.getAnalyzed() + "건 중 " + item + " 언급 " + quotes.size() + "건", 13, false, Style.SUB));
		head.add(ht, BorderLayout.CENTER);
		head.setMaximumSize(new Dimension(Integer.MAX_VALUE, head.getPreferredSize().height));
		reviewBox.add(head);
		reviewBox.add(Box.createVerticalStrut(10));
		reviewBox.add(Style.wrap("'" + item + "' 관련 아쉬운 점을 강조했어요. 최신 리뷰부터 보여 줘요.", 12, false, Style.SUB));
		reviewBox.add(Box.createVerticalStrut(10));

		for (Quote q : quotes) {
			RoundPanel c = new RoundPanel(Color.WHITE, 18, true);
			c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
			c.setBorder(new EmptyBorder(14, 16, 17, 16));
			c.add(new ReviewItem(q, true));   // 누르면 전문이 펼쳐진다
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
