import java.awt.*;
import javax.swing.*;

// 리뷰 한 개: 별점·작성일 + 형광펜 친 본문 (상세 화면과 리뷰 화면이 함께 쓴다).
// 긴 리뷰는 형광펜 구절을 가운데 두고 3줄만 보여 준다. 펼칠 수 있게 만들면 '더 보기'를 눌러 전문을 본다
public class ReviewItem extends JPanel {
	static final int PREVIEW_LINES = 3;

	// 상세 화면의 미리 보기: 3줄만, 펼치기 없음
	ReviewItem(Quote q) {
		this(q, false);
	}

	ReviewItem(Quote q, boolean expandable) {
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);
		setAlignmentX(LEFT_ALIGNMENT);
		JPanel meta = Style.row();
		// 별점 0은 0점이 아니라 별점 정보가 없다는 뜻이라 별을 그리지 않는다
		if (q.getStar() > 0) {
			meta.add(Style.text("★".repeat(q.getStar()), 12, false, new Color(245, 170, 30)));
			meta.add(Style.text("★".repeat(5 - q.getStar()) + "  ", 12, false, new Color(215, 218, 222)));
		}
		meta.add(Style.text(q.getMonth(), 11, false, Style.SUB));
		add(meta);
		add(Box.createVerticalStrut(4));
		HighlightText body = new HighlightText(q.getText(), q.getHighlight(), Style.font(13, false), Style.INK);
		body.setMaxLines(PREVIEW_LINES);
		add(body);
		if (!expandable) return;

		// 더 보기 / 접기: 3줄로 잘릴 만큼 긴 리뷰에만 보인다
		JLabel more = Style.text("더 보기", 12, true, Style.SUB);
		more.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		more.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
		more.setVisible(false);
		add(more);
		Runnable sync = () -> {
			more.setVisible(body.isLong());
			more.setText(body.getMaxLines() == 0 ? "접기" : "더 보기");
		};
		body.setOnCutChange(sync);
		java.awt.event.MouseAdapter toggle = new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (!body.isLong()) return;
				body.setMaxLines(body.getMaxLines() == 0 ? PREVIEW_LINES : 0);
				DragScroll.revealOpened(body, more, body.getMaxLines() == 0);
				sync.run();
				revalidate();
				repaint();
			}
		};
		more.addMouseListener(toggle);
		body.addMouseListener(toggle);
		body.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}
}
