import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 자유 후기 필터. 선택한 항목이 없으면 전체를 보여 준다.
final class StoryFilters extends JPanel {
	private final MotionButton toggle = button("");
	private final MotionButton reset = button("초기화");
	private final JPanel choices = new JPanel(new GridLayout(0,2,6,5));
	private final Map<String,MotionButton> buttons = new LinkedHashMap<>();
	private final Set<String> selected;
	private final Runnable refresh;

	private final Map<UseMode,MotionButton> modes = new EnumMap<>(UseMode.class);
	private final ShopVoices voices;
	private UseMode mode;

	UseMode mode() { return mode; }

	StoryFilters(ShopVoices voices, Set<String> selected, Runnable refresh) {
		super(new BorderLayout());
		this.voices = voices;
		this.selected = selected;
		this.refresh = refresh;
		setAlignmentX(LEFT_ALIGNMENT);
		setOpaque(false);
		JPanel header = Style.row();
		toggle.setHorizontalTextPosition(SwingConstants.LEFT);
		toggle.setIcon(new Icon() {
			public int getIconWidth() { return 16; }
			public int getIconHeight() { return 16; }
			public void paintIcon(Component c, Graphics graphics, int x, int y) {
				Graphics2D g = (Graphics2D)graphics.create();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
				g.translate(x+8,y+8);
				if (choices.isVisible()) g.rotate(Math.PI);
				g.setColor(c.getForeground());
				g.setStroke(new BasicStroke(1.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
				g.drawPolyline(new int[]{-4,0,4},new int[]{-2,2,-2},3);
				g.dispose();
			}
		});
		toggle.addActionListener(e -> expand(!choices.isVisible()));
		reset.setForeground(Style.BRAND.darker());
		reset.addActionListener(e -> {
			mode = null;
			selected.clear();
			updateSelection();
		});
		header.add(toggle);
		for (UseMode option : UseMode.values()) {
			MotionButton b = button(option.getLabel());
			b.addActionListener(e -> {
				mode = mode==option ? null : option;
				updateSelection();
			});
			modes.put(option,b);
			header.add(Box.createHorizontalStrut(6));
			header.add(b);
		}
		header.add(Box.createHorizontalGlue());
		header.add(reset);
		add(header,BorderLayout.NORTH);
		choices.setBorder(new EmptyBorder(6,0,3,0));
		choices.setOpaque(false);
		choices.setVisible(false);
		Map<String, Integer> counts = voices.storyCounts();
		for (String key : counts.keySet()) {
			int count = counts.get(key);
			MotionButton b = button(key+"  "+count);
			b.setPreferredSize(new Dimension(130,32));
			b.addActionListener(e -> {
				if (!selected.remove(key)) selected.add(key);
				updateSelection();
			});
			buttons.put(key,b);
			choices.add(b);
		}
		add(choices);
		updateLabels();
	}

	private static MotionButton button(String text) {
		MotionButton b = new MotionButton(text) {
			@Override protected void paintComponent(Graphics graphics) {
				Graphics2D g = (Graphics2D)graphics.create();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
				int w = getWidth()-1, h = getHeight()-1;
				if (isSelected()) {
					g.setColor(Style.INK);
					g.fillRoundRect(0,0,w,h,h,h);
				} else {
					g.setColor(new Color(220,225,231));
					g.drawRoundRect(0,0,w,h,h,h);
				}
				g.dispose();
				super.paintComponent(graphics);
			}
		};
		b.setBorder(new EmptyBorder(6,10,6,10));
		b.setFont(Style.font(12,true));
		b.setForeground(Style.INK);
		b.setContentAreaFilled(false);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return b;
	}

	@Override public Dimension getMaximumSize() {
		return new Dimension(Integer.MAX_VALUE,getPreferredSize().height);
	}

	private void expand(boolean open) {
		choices.setVisible(open);
		updateLabels();
		revalidate();
		repaint();
		DragScroll.revealOpened(toggle,choices,open);
	}

	private void updateLabels() {
		if (selected.isEmpty()) toggle.setText("아쉬운 점");
		else if (selected.size() == 1) toggle.setText(selected.iterator().next());
		else toggle.setText("항목 " + selected.size() + "개");
		mark(toggle,!selected.isEmpty() || choices.isVisible());
		reset.setVisible(!selected.isEmpty() || mode!=null);
		for (UseMode key : modes.keySet()) {
			mark(modes.get(key), key == mode);
		}
		Map<String, Integer> counts = voices.storyCounts(mode);
		for (String key : buttons.keySet()) {
			MotionButton b = buttons.get(key);
			b.setText(key + "  " + counts.get(key));
			mark(b, selected.contains(key));
		}
	}

	private static void mark(MotionButton b, boolean on) {
		b.setSelected(on);
		b.setForeground(on ? Color.WHITE : Style.INK);
	}

	private void updateSelection() {
		updateLabels();
		refresh.run();
		revalidate();
		repaint();
	}

	void selectOnly(String key) {
		selected.clear();
		selected.add(key);
		mode = null;
		expand(false);
		updateSelection();
	}
}
