import java.awt.*;
import javax.swing.*;

// 리뷰 한 개: 별점·작성 월 + 형광펜 친 전문 (상세 화면과 리뷰 화면이 함께 쓴다)
public class ReviewItem extends JPanel {
	ReviewItem(Quote q) {
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);
		setAlignmentX(LEFT_ALIGNMENT);
		JPanel meta = Style.row();
		meta.add(Style.text("★".repeat(q.getStar()), 12, false, new Color(245, 170, 30)));
		meta.add(Style.text("★".repeat(5 - q.getStar()), 12, false, new Color(215, 218, 222)));
		meta.add(Style.text("  " + q.getMonth(), 11, false, Style.SUB));
		add(meta);
		add(Box.createVerticalStrut(4));
		add(new HighlightText(q.getText(), q.getHighlight(), Style.font(13, false), Style.INK));
	}
}
