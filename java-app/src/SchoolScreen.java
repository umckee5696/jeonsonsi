import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

final class SchoolScreen extends JPanel {
	private final MotionButton field = new MotionButton("학교 선택");
	private final JPanel choices = new JPanel();
	private final JButton confirm = ExperienceDialog.Chip.mainButton("다음");
	private final Chevron arrow = new Chevron(Chevron.Dir.DOWN, Style.SUB);
	private final JLabel title = Style.text("", 16, true, Style.INK);
	private final JLabel logo = new JLabel("", SwingConstants.CENTER);
	private final JLabel name = Style.text("", 21, true, Style.INK);
	private final JLabel hint = Style.text("", 12, false, Style.SUB);
	private final JButton back = Style.circleButton("back");
	private final JPanel preview = new JPanel(new BorderLayout());
	private final JScrollPane scroll = Style.scroll(choices);

	SchoolScreen(Runnable selectHansung, Runnable goBack) {
		super(new BorderLayout(0, 8));
		setBackground(Color.WHITE);
		setBorder(BorderFactory.createEmptyBorder(8, 18, 18, 18));
		JPanel bar = new JPanel(new BorderLayout());
		bar.setOpaque(false);
		back.addActionListener(e -> goBack.run());
		bar.add(back, BorderLayout.WEST);
		title.setHorizontalAlignment(SwingConstants.CENTER);
		bar.add(title);
		bar.add(Box.createHorizontalStrut(38), BorderLayout.EAST);
		add(bar, BorderLayout.NORTH);

		JPanel center = new JPanel(new BorderLayout(0, 8));
		center.setOpaque(false);
		JPanel form = new JPanel(new BorderLayout(0, 8));
		form.setOpaque(false);
		preview.setOpaque(false);
		preview.setBorder(BorderFactory.createEmptyBorder(0, 0, 24, 0));
		name.setHorizontalAlignment(SwingConstants.CENTER);
		preview.add(logo);
		preview.add(name, BorderLayout.SOUTH);
		form.add(preview, BorderLayout.NORTH);
		form.add(Style.text("학교", 12, true, Style.INK));
		configure(field);
		field.outlineOnHover();
		field.setLayout(new BorderLayout());
		field.add(arrow, BorderLayout.EAST);
		field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(218,222,228)),
				BorderFactory.createEmptyBorder(0, 14, 0, 14)));
		field.addActionListener(e -> expand(!scroll.isVisible()));
		form.add(field, BorderLayout.SOUTH);
		center.add(form, BorderLayout.NORTH);
		choices.setLayout(new BoxLayout(choices, BoxLayout.Y_AXIS));
		choices.setBackground(Color.WHITE);
		option("한성대학교", "hansung.jpg", true);
		option("고려대학교", "korea.png", false);
		option("국민대학교", "kookmin.png", false);
		option("동덕여자대학교", "dongduk.png", false);
		option("성균관대학교", "skku.png", false);
		option("성신여자대학교", "sungshin.jpg", false);
		scroll.getViewport().setBackground(Color.WHITE);
		center.add(scroll);
		hint.setVerticalAlignment(SwingConstants.TOP);
		hint.setBorder(BorderFactory.createEmptyBorder(8,0,0,0));
		center.add(hint, BorderLayout.SOUTH);
		add(center);
		confirm.addActionListener(e -> selectHansung.run());
		add(confirm, BorderLayout.SOUTH);
		reset(true);
	}

	void reset(boolean first) {
		title.setText(first ? "학교 선택" : "학교 바꾸기");
		back.setEnabled(!first);
		back.setVisible(!first);
		title.setBorder(BorderFactory.createEmptyBorder(0, first ? 38 : 0, 0, 0));
		title.setPreferredSize(new Dimension(180,38));
		if (!first) {
			select("한성대학교", "hansung.jpg", true);
			return;
		}
		name.setText("");
		logo.setIcon(null);
		logo.setText("");
		field.setText("학교를 선택해 주세요");
		field.setForeground(Style.SUB);
		hint.setText("다른 학교는 순서대로 열릴 예정이에요");
		confirm.setEnabled(false);
		expand(false);
	}

	private void select(String school, String file, boolean available) {
		name.setText(school);
		logo.setIcon(mark(file, 112));
		field.setText(school);
		field.setForeground(Style.INK);
		hint.setText(available ? "다른 학교는 순서대로 열릴 예정이에요" : "시연 데이터 없음 · 한성대학교만 이용할 수 있어요");
		confirm.setEnabled(available);
		expand(false);
	}

	private void expand(boolean open) {
		scroll.setVisible(open);
		hint.setVisible(!open);
		preview.setPreferredSize(new Dimension(280, open ? 155 : 220));
		arrow.setDir(open ? Chevron.Dir.UP : Chevron.Dir.DOWN);
		if (open) scroll.getVerticalScrollBar().setValue(0);
		revalidate();
		repaint();
	}

	private void configure(JButton b) {
		b.setPreferredSize(new Dimension(280, 40));
		b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
		b.setHorizontalAlignment(SwingConstants.LEFT);
		b.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 15));
		b.setContentAreaFilled(false);
		b.setFont(Style.font(13, true));
		b.setForeground(Style.INK);
		b.setIconTextGap(12);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	private void option(String name, String file, boolean available) {
		JButton b = new MotionButton(name, mark(file, 26));
		b.setPressedIcon(b.getIcon());
		configure(b);

		String label = available ? "시연 데이터 있음" : "시연 데이터 없음";
		Color color = available ? new Color(175, 76, 0) : Style.SUB;
		b.setLayout(new BorderLayout());
		b.add(Style.text(label, 11, false, color), BorderLayout.EAST);
		b.getAccessibleContext().setAccessibleName(name + " " + label);
		b.addActionListener(e -> select(name, file, available));
		choices.add(b);
	}

	// 흰 바탕에 인쇄된 파란 교표를 홈 배경 위에서도 같은 색으로 표시한다.
	private static BufferedImage hansungMark(BufferedImage src) {
		BufferedImage result = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++) {
			for (int x = 0; x < src.getWidth(); x++) {
				Color c = new Color(src.getRGB(x, y));
				int white = Math.min(c.getRed(), Math.min(c.getGreen(), c.getBlue()));
				int alpha = 255 - white;
				if (alpha < 12) continue;
				result.setRGB(x, y, new Color((c.getRed()-white)*255/alpha,
						(c.getGreen()-white)*255/alpha, (c.getBlue()-white)*255/alpha, alpha).getRGB());
			}
		}
		return result;
	}

	private static BufferedImage schoolSymbol(String file, BufferedImage source) {
		switch (file) {
			case "hansung.jpg": return hansungMark(source.getSubimage(230, 65, 218, 218));
			case "korea.png": return source.getSubimage(0, 0, 209, 281);
			case "kookmin.png": return source.getSubimage(59, 59, 124, 124);
			case "skku.png": return source.getSubimage(43, 43, 182, 182);
			case "sungshin.jpg": return source.getSubimage(19, 18, 106, 106);
			default: return source;
		}
	}

	static Icon mark(String file, int size) {
		try {
			BufferedImage source = ImageIO.read(new File("icons/schools", file));
			// 대학별 원본에서 컬러 심볼 영역만 표시한다.
			BufferedImage img = schoolSymbol(file, source);
			return new Icon() {
				public int getIconWidth() { return size; }
				public int getIconHeight() { return size; }
				public void paintIcon(Component c, Graphics g, int x, int y) {
					Graphics2D ctx = (Graphics2D) g.create();
					ctx.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
					double scale = (double) size / Math.max(img.getWidth(), img.getHeight());
					int w = (int)Math.round(img.getWidth()*scale), h = (int)Math.round(img.getHeight()*scale);
					ctx.drawImage(img, x+(size-w)/2, y+(size-h)/2, w, h, c);
					ctx.dispose();
				}
			};
		} catch (IOException ex) {
			return null;
		}
	}
}
